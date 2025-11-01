package com.ik.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ik.exam.common.CacheConstants;
import com.ik.exam.entity.PaperQuestion;
import com.ik.exam.entity.Question;
import com.ik.exam.entity.QuestionAnswer;
import com.ik.exam.entity.QuestionChoice;
import com.ik.exam.mapper.PaperQuestionMapper;
import com.ik.exam.mapper.QuestionAnswerMapper;
import com.ik.exam.mapper.QuestionChoiceMapper;
import com.ik.exam.mapper.QuestionMapper;
import com.ik.exam.service.QuestionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ik.exam.utils.RedisUtils;
import com.ik.exam.vo.QuestionQueryVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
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

    @Autowired
    private RedisUtils redisUtils;

    @Autowired
    private PaperQuestionMapper paperQuestionMapper;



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
        fullQuestionChoiceAndAnswer(questionPage.getRecords());
    }

    private void fullQuestionChoiceAndAnswer(List<Question> questionList){
        //2. 查询题目对应的所有的选项和所以有的答案
        //获取所有的题目id
        List<Long> questionIds = questionList.stream().map(Question::getId).collect(Collectors.toList());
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
        questionList.forEach(question -> {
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


    @Override
    public Question getQuestionById(Long id) {
        //1. 查询题目基本信息
        Question question = getById(id);
        if (question == null){
            throw new RuntimeException("查询id为%s的题目不存在！".formatted(id));
        }
        //2.查询题目对应的答案
        QuestionAnswer questionAnswer = questionAnswerMapper.selectOne(new LambdaQueryWrapper<QuestionAnswer>().eq(QuestionAnswer::getQuestionId, id));
        question.setAnswer(questionAnswer);
        //3.查询题目对应的选项
        if("CHOICE".equals(question.getType())){
            List<QuestionChoice> questionChoices = questionChoiceMapper.selectList(new LambdaQueryWrapper<QuestionChoice>().eq(QuestionChoice::getQuestionId, id));
            question.setChoices(questionChoices);
        }

        //5.进行redis的数据缓存zset
        new Thread(()->{
            incrementQuestionScore(question.getId());
        }).start();

        return question;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void saveQuestion(Question question) {
        //1.先判断不能重复，同一个type类型下（选择题 简单 判断题） tile不能重复
        LambdaQueryWrapper<Question> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Question::getType,question.getType());
        queryWrapper.eq(Question::getTitle,question.getTitle());
        long count = count(queryWrapper);
        if (count > 0){
            throw new RuntimeException("在%s类型下，题目%s已经存在！".formatted(question.getType(),question.getTitle()));
        }
        //2.保存题目（先保存题目才有题目id，才可以进行后续的答案何选项保存）
        save(question);
        //3.判断是不是选择题，是，根据选项的正确给答案赋值，同时将选项插入到选项表中
        QuestionAnswer answer = question.getAnswer();//获取答案对象如果是选择题答案属性为null

        answer.setQuestionId(question.getId());

        if ("CHOICE".equals(question.getType())){
            List<QuestionChoice> questionChoices = question.getChoices();//获取选项集合
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < questionChoices.size(); i++) {
                QuestionChoice choice = questionChoices.get(i);
                choice.setSort(i);
                choice.setQuestionId(question.getId());
                //保存选项
                questionChoiceMapper.insert(choice);

                if (choice.getIsCorrect()){
                    if (sb.length() > 0){
                        sb.append(",");
                    }
                    sb.append((char)('A'+i));
                }
                //通过选项给答案赋值
                answer.setAnswer(sb.toString());
            }
        }
        questionAnswerMapper.insert(answer);
    }

    @Override
    public void updateQuestion(Question question) {
        //1.进行判断不同的题目id的title不能相同
        LambdaQueryWrapper<Question> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.ne(Question::getId, question.getId());  // 排除当前ID
        queryWrapper.eq(Question::getType, question.getType()); // 检查类型
        queryWrapper.eq(Question::getTitle,question.getTitle());
        long count = count(queryWrapper);
        if (count > 0){
            throw new RuntimeException("在%s类型下，题目%s已经存在！".formatted(question.getType(),question.getTitle()));
        }

        //2.进行题目信息的更新
        updateById(question);

        //3.获取答案对象
        //答案对象有ID
        QuestionAnswer answer = question.getAnswer();

        //4.判断是选择题（1.删除原有选项2.添加新的选项3.拼接正确的答案4.给答案对象答案赋值）
        if ("CHOICE".equals(question.getType())){
            List<QuestionChoice> questionChoices = question.getChoices();
            //删除原有选项
            questionChoiceMapper.delete(new LambdaQueryWrapper<QuestionChoice>().eq(QuestionChoice::getQuestionId,question.getId()));
            //接受新的答案
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < questionChoices.size(); i++) {
                QuestionChoice choice = questionChoices.get(i);
                choice.setId(null);
                choice.setCreateTime(null);
                choice.setUpdateTime(null);
                choice.setSort(i);
                choice.setQuestionId(question.getId());
                questionChoiceMapper.insert(choice);
                if (choice.getIsCorrect()){
                    if (sb.length() > 0){
                        sb.append(",");
                    }
                    sb.append((char)('A'+i));
                }
            }
            answer.setAnswer(sb.toString());
        }
        //5.更新答案
        questionAnswerMapper.updateById(answer);

    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void removeQuestion(Long id) {
        //1.检查是否有关联的试卷题目,有删除失败
        LambdaQueryWrapper<PaperQuestion> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(PaperQuestion::getQuestionId,id);
        Long count = paperQuestionMapper.selectCount(queryWrapper);
        if (count > 0){
            throw new RuntimeException("id为%s的题目，被试卷正在被引用，引用次数为%s，不能删除！".formatted(id,count));
        }
        //2.删除题目
        removeById(id);
        //3.删除关联的子数据，选项答案
        questionChoiceMapper.delete(new LambdaQueryWrapper<QuestionChoice>().eq(QuestionChoice::getQuestionId,id));
        questionAnswerMapper.delete(new LambdaQueryWrapper<QuestionAnswer>().eq(QuestionAnswer::getQuestionId,id));
    }

    @Override
    public List<Question> getPopularQuestions(Integer size) {

        //定义一个集合存储热门题目
        ArrayList<Question> popularQuestion = new ArrayList<>();

        //1.查询redis中缓存的题目id（按照顺序访问倒序查询）
        Set<Object> popularIds = redisUtils.zReverseRange(CacheConstants.POPULAR_QUESTIONS_KEY, 0, size - 1);
        //2.根据查询的id查询对应的热门题目集合
        if (!ObjectUtils.isEmpty(popularIds)){
            List<Long> longList = popularIds.stream().map(id -> Long.valueOf(id.toString())).collect(Collectors.toList());
            //处理热门题目
            //List<Question> questionList = listByIds(longList);
            for (Long id : longList){
                Question question = getById(id);
                //校验：id有，但是题目已经被删除！redis的数据和数据库数据不同步问题！
                if (question != null){
                    popularQuestion.add(question);
                }
            }
        }
        //3.检查热门题目集合数量是否满足size条
        int diff = size - popularQuestion.size();
        //4.不满足，我们需要自己补充（题目表查询 -》 查询最新的题目）
        if (diff > 0){
            //从数据库查询最新的题目 diff个
            LambdaQueryWrapper<Question> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.orderByDesc(Question::getCreateTime);//根据题目倒序

            //已有的id进行过滤和排除
            List<Long> exisQuestionId = popularQuestion.stream().map(Question::getId).collect(Collectors.toList());
            queryWrapper.notIn(!ObjectUtils.isEmpty(exisQuestionId), Question::getId, exisQuestionId);
            //切割指定的diff条
            queryWrapper.last("limit " + diff);//在我们sql语句最后添加一段sql
            List<Question> newQuestions = list(queryWrapper);
            popularQuestion.addAll(newQuestions);
        }
        //5.给题目进行选项和答案赋值
        fullQuestionChoiceAndAnswer(popularQuestion);
        return popularQuestion;
    }

    //方法进行题目加分，在排行榜中，被异步调用
    private void incrementQuestionScore(Long questionId){
        Double score = redisUtils.zIncrementScore(CacheConstants.POPULAR_QUESTIONS_KEY, questionId, 1);
        log.debug("完成id:{}题目的热榜分数累计，累计后的分数为：{}",questionId,score);
    }

}