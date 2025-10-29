package com.ik.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ik.exam.entity.Question;
import com.ik.exam.entity.QuestionAnswer;
import com.ik.exam.entity.QuestionChoice;
import com.ik.exam.mapper.QuestionAnswerMapper;
import com.ik.exam.mapper.QuestionChoiceMapper;
import com.ik.exam.mapper.QuestionMapper;
import com.ik.exam.service.QuestionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ik.exam.vo.QuestionQueryVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 题目Service实现类
 * 实现题目相关的业务逻辑
 */
@Slf4j
@Service
public class QuestionServiceImpl extends ServiceImpl<QuestionMapper, Question> implements QuestionService {

    @Autowired
    private  QuestionMapper questionMapper;

    @Autowired
    private QuestionChoiceMapper questionChoiceMapper;


    @Autowired
    private QuestionAnswerMapper questionAnswerMapper;

    //方案二：分步查询
    @Override
    public void queryQuestionListByPage(Page<Question> questionPage, QuestionQueryVo questionQueryVo) {
        questionMapper.selectQuestionPage(questionPage, questionQueryVo);
    }

    //方案三：java代码处理
    @Override
    public void queryQuestionListByStream(Page<Question> questionPage, QuestionQueryVo questionQueryVo) {
        //1. 查询单表的分页+动态条件查询（mybatis-plus）
        LambdaQueryWrapper<Question> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(questionQueryVo.getCategoryId() != null, Question::getCategoryId, questionQueryVo.getCategoryId());
        queryWrapper.eq(!ObjectUtils.isEmpty(questionQueryVo.getType()), Question::getType, questionQueryVo.getType());
        queryWrapper.like(!ObjectUtils.isEmpty(questionQueryVo.getKeyword()),Question::getTitle, questionQueryVo.getKeyword());
        queryWrapper.orderByDesc(Question::getCreateTime);
        page(questionPage,queryWrapper);

        if (ObjectUtils.isEmpty(questionPage.getRecords())){
            log.debug("没有符合条件的题目信息，后续可以终止！直接返回结果即可！");
            return;
        }
        //2. 查询题目对应的所有的选项和所以有的答案
        //获取所有的题目id
        List<Long> questionIds = questionPage.getRecords().stream().map(Question::getId).collect(Collectors.toList());
        //查询所有选项
        LambdaQueryWrapper<QuestionChoice> questionChoiceQueryWrapper = new LambdaQueryWrapper<>();
        questionChoiceQueryWrapper.in(QuestionChoice::getQuestionId,questionIds);
        List<QuestionChoice> questionChoices = questionChoiceMapper.selectList(questionChoiceQueryWrapper);
        //把选项和答案封装到题目中
        LambdaQueryWrapper<QuestionAnswer> questionAnswerQueryWrapper = new LambdaQueryWrapper<>();
        questionAnswerQueryWrapper.in(QuestionAnswer::getQuestionId,questionIds);
        List<QuestionAnswer> questionAnswers = questionAnswerMapper.selectList(questionAnswerQueryWrapper);
        //3. 题目的选项和档案集合转成map格式
        //题目答案转成map
        Map<Long, QuestionAnswer> questionAnswerMap = questionAnswers.stream().collect(Collectors.toMap(QuestionAnswer::getQuestionId, a -> a));
        //题目选项转成map
        Map<Long, List<QuestionChoice>> questionChoiceMap = questionChoices.stream().collect(Collectors.groupingBy(QuestionChoice::getQuestionId));

        //4.循环题目列表,进行题目的选项和方案赋值工作
        questionPage.getRecords().forEach(question -> {
            //给题目的答案赋值
            question.setAnswer(questionAnswerMap.get(question.getId()));
            //给题目的选项赋值(只有选择题才有选项，选择的type=CHOICE)
            if ("CHOICE".equals(question.getType())) {
                //只要市选项的操作，一定要考虑排序
                List<QuestionChoice> qc = questionChoiceMap.get(question.getId());
                //字段进行排序 从小到大正序
                if (!ObjectUtils.isEmpty(qc)) {
                    qc.sort(Comparator.comparing(QuestionChoice::getSort));
                    question.setChoices(qc);
                }
            }
        });
    }
}