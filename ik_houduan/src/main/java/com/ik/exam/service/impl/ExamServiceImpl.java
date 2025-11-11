package com.ik.exam.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ik.exam.entity.AnswerRecord;
import com.ik.exam.entity.ExamRecord;
import com.ik.exam.entity.Paper;
import com.ik.exam.entity.Question;
import com.ik.exam.mapper.AnswerRecordMapper;
import com.ik.exam.mapper.ExamRecordMapper;
import com.ik.exam.service.AnswerRecordService;
import com.ik.exam.service.ExamService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ik.exam.service.KimiAiService;
import com.ik.exam.service.PaperService;
import com.ik.exam.vo.StartExamVo;
import com.ik.exam.vo.SubmitAnswerVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


/**
 * 考试服务实现类
 */
@Service
@Slf4j
public class ExamServiceImpl extends ServiceImpl<ExamRecordMapper, ExamRecord> implements ExamService {

    @Autowired
    private PaperService paperService;
    @Autowired
    private AnswerRecordMapper answerRecordMapper;
    @Autowired
    private AnswerRecordService answerRecordService;
    @Autowired
    private KimiAiService kimiAiService;

    /**
     * 获取考试详情
     * @param examId
     * @return
     */
    @Override
    public ExamRecord getExamRecordDetail(Integer examId) {
        //根据id查询考试记录对象
          ExamRecord examRecord = getById(examId);
        if (examRecord == null){
            throw new RuntimeException("考试记录已经被删除，请重新考试");
        }
        //根据考试记录对象中的试卷对象id获取试卷对象
        Paper paper = paperService.getPaperInfo(examRecord.getExamId());
        examRecord.setPaper(paper);
        //根据考试记录id查询对应的答题记录集合
        LambdaQueryWrapper<AnswerRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AnswerRecord::getExamRecordId, examId);
        List<AnswerRecord> answerRecords = answerRecordMapper.selectList(queryWrapper);
        //答题记录顺序和试卷的题目顺序相同
        if (!ObjectUtils.isEmpty(answerRecords)){
            //按照试卷中的题目顺序给答题记录排序
           List<Long> questionIds = paper.getQuestions().stream().map(Question::getId)
                   .collect(Collectors.toList());
           //根据考试记录对应题目id在题目集合中的顺序进行排序
           answerRecords.sort((a1, a2) ->{
               int a1index = questionIds.indexOf(a1.getQuestionId());
               int a2index = questionIds.indexOf(a2.getQuestionId());
               return Integer.compare(a1index, a2index);
            });
           //装到考试记录对象中
            examRecord.setAnswerRecords(answerRecords);
        }
        return examRecord;
    }

    /**
     * 创建和保存考试记录业务(开始考试)
     * @param startExamVo
     * @return
     */
    @Override
    public ExamRecord saveExam(StartExamVo startExamVo) {
        //检查考生在当前选择的试卷是否存在正在进行中的考试，存在就返回源对象
        LambdaQueryWrapper<ExamRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ExamRecord::getStudentName, startExamVo.getStudentName());
        //试卷id
        queryWrapper.eq(ExamRecord::getExamId, startExamVo.getPaperId());
        queryWrapper.eq(ExamRecord::getStatus,"进行中");
        ExamRecord examRecord = getOne(queryWrapper);
        if (examRecord != null){
            log.debug("考生：{},在paperID:{}试卷中有存在正在进行的考试记录,直接返回对应的考试记录：{}",
                    startExamVo.getStudentName(),startExamVo.getPaperId(),examRecord.getId());
            return examRecord;
        }
        //补全考试记录对象的属性（进行中 已完成 已批阅）
        examRecord = new ExamRecord();
        examRecord.setExamId(startExamVo.getPaperId());//试卷ID
        examRecord.setStudentName(startExamVo.getStudentName());//考生姓名
        examRecord.setStatus("进行中");
        examRecord.setStartTime(LocalDateTime.now());
        examRecord.setWindowSwitches(0);
        //进行考试记录对象保存
        save(examRecord);
        //返回对应的考试记录
        return examRecord;
    }

    /**
     * 提交考试记录并且进行判断调用
     * @param examRecordId
     * @param answers
     */
    @Override
    public void submitExam(Integer examRecordId, List<SubmitAnswerVo> answers) throws InterruptedException {
        //将集合转成AnswerRecord对象集合
        if (!ObjectUtils.isEmpty( answers)) {
            List<AnswerRecord> answerRecordList = answers.stream().map(vo ->new AnswerRecord(examRecordId,vo.getQuestionId(),vo.getUserAnswer()))
                    .collect(Collectors.toList());
            //批量保存
            answerRecordService.saveBatch(answerRecordList);
        }
        //修改考试记录
        ExamRecord examRecord = getById(examRecordId);
        examRecord.setEndTime(LocalDateTime.now());
        examRecord.setStatus("已完成");
        updateById(examRecord);

        //完成判卷
        gradeExam(examRecordId);
    }

    /**
     * AI智能判卷功能
     * @param examRecordId
     * @return
     */
    @Override
    public ExamRecord gradeExam(Integer examRecordId) throws InterruptedException {
        //获取考试信息
        ExamRecord examRecord = getExamRecordDetail(examRecordId);
        //校验考试记录的试卷是否被删除
        Paper paper = examRecord.getPaper();
        if (paper == null){
            examRecord.setStatus("已批阅");
            //AI评价
            examRecord.setAnswers("考试对应试卷已经被删除，无法判卷！");
            examRecord.setScore(0);
            updateById(examRecord);
            log.warn("考试没有正常判卷，原因id={}的考试记录已经被删除！", examRecordId);
            return examRecord;
        }
        //校验提交的试卷记录是否为空
        List<AnswerRecord> answerRecords = examRecord.getAnswerRecords();
        System.out.println("试卷记录！！！！！！！！！！！！！！！！！！！！！！！！！！！！");
        System.out.println(answerRecords);
        if (ObjectUtils.isEmpty(answerRecords)) {
            //白卷
            examRecord.setStatus("已批阅");
            //AI评价
            examRecord.setAnswers("学生提交答题信息为空！直接判0！");
            examRecord.setScore(0);
            updateById(examRecord);
            log.warn("id={}的考试因学生提交为白卷！直接判0！", examRecordId);
            return examRecord;
        }
        //记录正确题目数量和分数
        //正确数量
        int correctCount = 0;
        //总分数
        int totalScore = 0;
        Map<Long, Question> questionMap = paper.getQuestions().stream().collect(Collectors.toMap(Question::getId, q->q));
        //判卷
        for (AnswerRecord answerRecord : answerRecords) {
            //正确题目
            Question question = questionMap.get(answerRecord.getQuestionId().longValue());
            if (question == null) {
                log.warn("id={}的考试记录对应的id={}的题目不存在！", examRecordId, answerRecord.getQuestionId());
                continue;
            }
            //正确答案
            String trueAnswer = question.getAnswer().getAnswer();
            //用户答案
            String userAnswer = answerRecord.getUserAnswer();
            if ("JUDGE".equals(question.getType())) {
                userAnswer = judgeTF(userAnswer);
            }
            try {
                //非简答题
                if(!"TEXT".equals(question.getType())) {
                    if(userAnswer.equals(trueAnswer)) {
                        answerRecord.setIsCorrect(1);
                        answerRecord.setScore(question.getPaperScore().intValue());
                    } else {
                        answerRecord.setIsCorrect(0);
                        answerRecord.setScore(0);
                    }
                } else {
                    //简答题
                    //ai判断
                    String prompt = kimiAiService.buildGradingPrompt(question, userAnswer, question.getPaperScore().intValue());
                    String result = kimiAiService.callKimiAI(prompt);
                    JSONObject jsonObject = JSONObject.parseObject(result);
                    //ai给分数
                    Integer aiScore = jsonObject.getInteger("score");
                    if (aiScore >= question.getPaperScore().intValue()) {
                        //完全正确
                        answerRecord.setScore(question.getPaperScore().intValue());
                        answerRecord.setIsCorrect(1);
                        answerRecord.setAiCorrection(jsonObject.getString("feedback"));
                    } else if (aiScore <= 0){
                        //完全错误
                        answerRecord.setScore(0);
                        answerRecord.setIsCorrect(0);
                        answerRecord.setAiCorrection(jsonObject.getString("reason"));
                    } else {
                        //部分正确
                        answerRecord.setScore(aiScore);
                        answerRecord.setIsCorrect(2);
                        answerRecord.setAiCorrection(jsonObject.getString("reason"));
                    }
                }
            }catch (Exception e) {
                answerRecord.setIsCorrect(0);
                answerRecord.setScore(0);
                answerRecord.setAiCorrection("判卷过程系统异常！按0分计算，请稍后再试！");
            }
            //计算得分和题目数量
            totalScore += answerRecord.getScore();
            if (answerRecord.getIsCorrect() == 1) {
                correctCount++;
            }
        }
        //更新数据
        answerRecordService.updateBatchById(answerRecords);
        //AI点评
        String summaryPrompt = kimiAiService.buildSummaryPrompt(totalScore, paper.getTotalScore().intValue(), paper.getQuestionCount(), correctCount);
        String summary = kimiAiService.callKimiAI(summaryPrompt);

        //更新考试记录
        examRecord.setScore(totalScore);
        examRecord.setAnswers(summary);
        examRecord.setStatus("已批阅");
        updateById(examRecord);
        return examRecord;
    }

    //判断题
    private String judgeTF(String userAnswer) {
        userAnswer = userAnswer.toUpperCase();
        switch (userAnswer) {
            case "T":
            case "TRUE" :
            case "对" :
            case "正确":
            case "1":
                return "TRUE";

            case "F":
            case "FALSE" :
            case "错" :
            case "错误":
            case "0":
            case "不对":
                return "FALSE";
            default:
                return userAnswer;
        }
    }
}