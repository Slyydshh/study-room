package com.ik.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ik.exam.entity.AnswerRecord;
import com.ik.exam.entity.ExamRecord;
import com.ik.exam.entity.Paper;
import com.ik.exam.entity.Question;
import com.ik.exam.mapper.AnswerRecordMapper;
import com.ik.exam.mapper.ExamRecordMapper;
import com.ik.exam.service.ExamService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ik.exam.service.PaperService;
import com.ik.exam.vo.StartExamVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import java.time.LocalDateTime;
import java.util.List;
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
    /**
     * 获取考试详情
     * @param examId
     * @return
     */
    @Override
    public ExamRecord getExamRecordDetail(Integer examId) {
        //根据id查询考试记录对象
        ExamRecord examRecord = getById(examId);
        if (examRecord != null){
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
}