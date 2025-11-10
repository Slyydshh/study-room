package com.ik.exam.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ik.exam.entity.ExamRecord;
import com.ik.exam.entity.Paper;
import com.ik.exam.entity.PaperQuestion;
import com.ik.exam.entity.Question;
import com.ik.exam.mapper.ExamRecordMapper;
import com.ik.exam.mapper.PaperMapper;
import com.ik.exam.mapper.QuestionMapper;
import com.ik.exam.service.PaperQuestionService;
import com.ik.exam.service.PaperService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ik.exam.vo.AiPaperVo;
import com.ik.exam.vo.PaperVo;
import com.ik.exam.vo.RuleVo;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;


/**
 * 试卷服务实现类
 */
@Slf4j
@Service
@Transactional
public class PaperServiceImpl extends ServiceImpl<PaperMapper, Paper> implements PaperService {

    @Resource
    private PaperMapper paperMapper;
    @Autowired
    private PaperQuestionService paperQuestionService;
    @Autowired
    private ExamRecordMapper examRecordMapper;
    @Autowired
    private QuestionMapper questionMapper;


    @Override
    @Transactional
    public Paper creatPaper(PaperVo paperVo) {

        Paper paper = new Paper();
        BeanUtils.copyProperties(paperVo, paper);
        paper.setStatus("DRAFT");// 创建时，默认为草稿状态
        // 没题目
        if (paperVo.getQuestions() == null) {
            paper.setTotalScore(BigDecimal.valueOf(0));
            paper.setQuestionCount(0);
            log.warn("当前试卷没有选择题目");
            save(paper);
            return paper;
        }
        // 有题目
        paper.setQuestionCount(paperVo.getQuestions().size());
        BigDecimal reduce = paperVo.getQuestions().values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        paper.setTotalScore(reduce);

        save(paper);
        log.info("创建试卷成功：{}", paper);

        List<PaperQuestion> collect = paperVo.getQuestions().entrySet().stream().map(entry ->
                new PaperQuestion(paper.getId().intValue(), entry.getKey().longValue(), entry.getValue())).collect(Collectors.toList());

        paperQuestionService.saveBatch(collect);// 批量保存

        log.info("保存试卷题目成功：{}", collect);

        return paper;
    }

    @Override
    public Paper updatePaper(Integer id, PaperVo paperVo) {
        Paper paper = getById(id);
        // log.info(paper.toString());

        if ("PUBLISHED".equals(paper.getStatus())) {
            log.warn("当前试卷已发布，无法修改");
            throw new RuntimeException("当前试卷已发布，无法修改");
        }

        LambdaQueryWrapper<Paper> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.ne(Paper::getId, id);
        queryWrapper.eq(Paper::getName, paperVo.getName());
        Long count = count(queryWrapper);
        if (count > 0) {
            throw new RuntimeException("当前试卷名称已存在,请更换名称");
        }

        BeanUtils.copyProperties(paperVo, paper);
        paper.setQuestionCount(paperVo.getQuestions().size());
        paper.setTotalScore(paperVo.getQuestions().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add));
        paperMapper.updateById(paper);

        // 删除原题目
        LambdaQueryWrapper<PaperQuestion> topicQueryWrapper = new LambdaQueryWrapper<>();
        topicQueryWrapper.eq(PaperQuestion::getPaperId, id);
        paperQuestionService.remove(topicQueryWrapper);

        // 添加新题目
        List<PaperQuestion> questionList = paperVo.getQuestions().entrySet().stream().map(entry -> {
            return new PaperQuestion(id, entry.getKey().longValue(), entry.getValue());
        }).collect(Collectors.toList());
        paperQuestionService.saveBatch(questionList);
        log.info("更新试卷成功：{}", paper);
        return paper;


    }

    @Override
    public void removePaper(Integer id) {
        Paper paper = getById(id);
        if ("PUBLISHED".equals(paper.getStatus())) {
            log.warn("当前试卷已发布，无法删除");
            throw new RuntimeException("当前试卷已发布，无法删除");
        }
        // ExamRecord为考试记录表
        LambdaQueryWrapper<ExamRecord> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(ExamRecord::getExamId, id);
        if (examRecordMapper.selectCount(lambdaQueryWrapper) > 0) {
            log.warn("当前试卷有考试记录，无法删除");
            throw new RuntimeException("当前试卷有 %s条 考试记录，无法删除".formatted(examRecordMapper.selectCount(lambdaQueryWrapper)));
        }
        // 删除试卷
        removeById(id);
        // 删除试卷题目
        LambdaQueryWrapper<PaperQuestion> paperQuestionWrapper = new LambdaQueryWrapper<PaperQuestion>().eq(PaperQuestion::getPaperId, id);
        paperQuestionService.remove(paperQuestionWrapper);
        log.info("删除试卷成功：{}", paper);
        log.info("删除试卷题目成功：{}", id);

    }

    @Override
    public Paper getPaperInfo(Integer id) {
        LambdaQueryWrapper<Paper> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Paper::getId, id);
        Paper paper = null;
        try {
            paper = getOne(queryWrapper);
        } catch (Exception e) {
            throw new RuntimeException("可能有多条数据,请联系管理员");
        }

        List<Question> questionsByPaperId = questionMapper.getQuestionsByPaperId(id);

        if (questionsByPaperId.isEmpty()) {
            log.warn("当前试卷没有题目");
            return paper;
        }
        questionsByPaperId.sort((o1, o2) -> questionType(o1.getType()) - questionType(o2.getType()));
        paper.setQuestions(questionsByPaperId);
        return paper;

    }

    @Override
    public Paper createPaperWithAI(AiPaperVo aiPaperVo) {
        Paper paper = new Paper();
        BeanUtils.copyProperties(aiPaperVo, paper);
        paper.setStatus("DRAFT");
        save(paper);

        // 设置试卷题目数和总分
        Integer questionCount = 0;
        BigDecimal totalScore = BigDecimal.ZERO;

        for (RuleVo ruleVo : aiPaperVo.getRules()) {
            if (ruleVo.getCount() == 0) {
                log.warn("当前规则没有题型");
                continue;
            }
            LambdaQueryWrapper<Question> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(Question::getType, ruleVo.getType());
            if (!ruleVo.getCategoryIds().isEmpty()) {
                queryWrapper.in(Question::getCategoryId, ruleVo.getCategoryIds());
            }
            List<Question> questions = questionMapper.selectList(queryWrapper);
            if (questions.isEmpty()) {
                log.warn("当前规则没有题目");
                continue;
            }

            if (ruleVo.getCount() > questions.size()) {
                log.warn("当前规则题数超过题目数量");
                ruleVo.setCount(questions.size());
            }

            questionCount += ruleVo.getCount(); // 题目数量
            totalScore = totalScore.add(BigDecimal.valueOf((long) ruleVo.getCount() * ruleVo.getScore()));  // 总分

            Collections.shuffle(questions);
            List<Question> questionList = questions.subList(0, ruleVo.getCount());
            // 题目集合转成stream流
            List<PaperQuestion> collect = questionList.stream().map(question -> new PaperQuestion(
                    paper.getId().intValue(), question.getId(), BigDecimal.valueOf(ruleVo.getScore()))).collect(Collectors.toList()
            );

            paperQuestionService.saveBatch(collect);


        }
        paper.setTotalScore(totalScore);
        paper.setQuestionCount(questionCount);

        return paper;
    }

    private Integer questionType(String type) {
        switch (type) {
            case "CHOOSE":      // 单选题
                return 1;
            case "JUDGE":       // 判断题
                return 2;
            case "TEXT":        // 填空题
                return 3;
            default:
                return 4;

        }

    }


}