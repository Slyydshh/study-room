package com.ik.exam.service.impl;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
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
import com.ik.exam.service.KimiAiService;
import com.ik.exam.service.QuestionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ik.exam.utils.ExcelUtil;
import com.ik.exam.utils.RedisUtils;
import com.ik.exam.vo.AiGenerateRequestVo;
import com.ik.exam.vo.QuestionImportVo;
import com.ik.exam.vo.QuestionQueryVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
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

    @Autowired
    private KimiAiService kimiAiService;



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

    /**
     * 根据文件生成预览数据集合
     * @param file
     * @return
     */
    @Override
    public List<QuestionImportVo> previceExcel(MultipartFile file) throws IOException {
        //1. 文件校验 (非空 | 格式问题 xls xlsx根式结尾)
        if (file.isEmpty()){
            throw new RuntimeException("生成预览数据的表格文件为空!");
        }

        String filename = file.getOriginalFilename();
        if (!filename.endsWith("xls") && !filename.endsWith("xlsx")){
            throw new RuntimeException("上传的文件格式错误,必须是xls或者xlsx格式!");
        }
        //2. ExcelUtils工具类解析file输入流 -> List<QuestionImporVo>
        List<QuestionImportVo> questionImportVoList = ExcelUtil.parseExcel(file);
        //3. 返回结果
        return questionImportVoList;
    }

    /**
     * 批量导入的题目信息
     * @param questions
     * @return
     */
    @Override
    public String importQuestions(List<QuestionImportVo> questions) {
        //1. 传入预览数据集合非空判断
        if (ObjectUtils.isEmpty(questions)){
            return "批量导入结束,本次没有题目导入!传递的数据为空!";
        }
        //2. 定义服务降级的代码结构
        int successNumber = 0;  //导入成功的数量
        for (QuestionImportVo questionImportVo : questions){
            try {
                //3.循环中, 进行vo -> question 以及进行题目保存业务的调用
                Question question = new Question();
                //目标和源的属性名相同
                //可以批量的给相同的属性赋值(questionImportVo的属性赋值给question)
                //参数1: 源对象  参数2: 目标对象  要求: 属性名相同的赋值
                //(1). questionImportVo -> question -> 属性 ->> question对象
                BeanUtils.copyProperties(questionImportVo, question);

                //(2). questionImportVo -> List<ChoiceImportDto> choices -> question 对象 ->> List<QuestionChoice> choices;  (选择题)
                if ("CHOICE".equals(question.getType())){
                    List<QuestionChoice> questionChoices = new ArrayList<>(questionImportVo.getChoices().size());
                    for (QuestionImportVo.ChoiceImportDto importVoChoice : questionImportVo.getChoices()){
                        QuestionChoice questionChoice = new QuestionChoice();
                        questionChoice.setContent(importVoChoice.getContent());
                        questionChoice.setIsCorrect(importVoChoice.getIsCorrect());
                        questionChoice.setSort(importVoChoice.getSort());
                        questionChoices.add(questionChoice);
                    }
                    //选项赋值给question对象
                    question.setChoices(questionChoices);
                }

                //(3). questionImportVo -> answer 和 keyword -> Answer对象 -> question 对象 ->> answer
                QuestionAnswer questionAnswer = new QuestionAnswer();
                //如果是判断题! questionImportVo.getAnswer() true false小写!  数据库中QuestionAnswer 答案必须是大写 前端 没有忽略大小写!
                if ("JUDGE".equals(question.getType())){
                    questionAnswer.setAnswer(questionImportVo.getAnswer().toUpperCase());
                }else {
                    questionAnswer.setAnswer(questionImportVo.getAnswer());
                }
                questionAnswer.setKeywords(questionImportVo.getKeywords());
                question.setAnswer(questionAnswer);

                //4. 调用保存业务
                saveQuestion(question);

                successNumber++;    //正确的数量++
            } catch (Exception e){
                log.error("保存{}题目的时候失败了!",questionImportVo.getTitle());
            }
        }

        //4. 拼接我们反馈的结构: 题目批量导入接口调用结束, 共计导入 x条, 数据一共 x 条!!
        String result = "题目批量导入接口调用结束, 共计导入 %s 条, 数据共%s条!!".formatted(successNumber, questions.size());
        return result;
    }

    /**
     * ai批量题目生成
     * @param request  生成题目的参数
     * @return  题目的预览数据
     */
    @Override
    public List<QuestionImportVo> aiGenerateQuestions(AiGenerateRequestVo request) throws InterruptedException {
        //1. 生成对应的提示词
        String prompt = kimiAiService.buildPrompt(request);
        log.debug("ai出题的条件为:{},生成的提示词为:{}",request,prompt);
        //2. 调用ai模型获取结果
        String response = kimiAiService.callKimiAI(prompt);
        //3. 进行结果的解析即可

        //3.1 增强JSON提取逻辑，处理各种可能的格式
        String resultJson = extractJsonFromResponse(response);

        if (resultJson == null || resultJson.trim().isEmpty()) {
            throw new RuntimeException("无法从AI响应中提取有效的JSON数据！响应内容为：" + response);
        }

        try {
            JSONObject jsonObject = JSONObject.parseObject(resultJson);
            JSONArray questions = jsonObject.getJSONArray("questions");

            // 添加验证：检查questions数组是否为空
            if (questions == null || questions.isEmpty()) {
                throw new RuntimeException("AI返回的题目数据为空！具体数据为：" + response);
            }

            List<QuestionImportVo> questionImportVoList = new ArrayList<>();
            for (int i = 0; i < questions.size(); i++) {
                try {
                    // 循环解析内容 {} = >> QuestionImportVo
                    JSONObject itemObject = questions.getJSONObject(i);

                    // 添加验证：检查必需字段是否存在
                    if (!itemObject.containsKey("title") || !itemObject.containsKey("type")
                            || !itemObject.containsKey("difficulty") || !itemObject.containsKey("score")) {
                        log.warn("第{}个题目缺少必需字段，跳过该题目", i + 1);
                        continue; // 跳过这个题目，继续处理下一个
                    }

                    QuestionImportVo questionImportVo = new QuestionImportVo();
                    questionImportVo.setTitle(itemObject.getString("title"));
                    questionImportVo.setType(itemObject.getString("type"));

                    // 处理multi字段，提供默认值
                    if (itemObject.containsKey("multi")) {
                        questionImportVo.setMulti(itemObject.getBoolean("multi"));
                    } else {
                        // 如果是选择题，默认multi为false；如果是多选题，应该显式设置为true
                        questionImportVo.setMulti(false);
                    }

                    questionImportVo.setCategoryId(request.getCategoryId());
                    questionImportVo.setDifficulty(itemObject.getString("difficulty"));
                    questionImportVo.setScore(itemObject.getInteger("score"));

                    // 处理analysis字段，提供默认值
                    if (itemObject.containsKey("analysis")) {
                        questionImportVo.setAnalysis(itemObject.getString("analysis"));
                    } else {
                        questionImportVo.setAnalysis("暂无解析");
                    }

                    // 增强answer字段处理逻辑
                    String answer = "";
                    if (itemObject.containsKey("answer")) {
                        answer = itemObject.getString("answer");
                    }

                    // 如果answer为空，尝试从选项中生成答案
                    if (answer == null || answer.trim().isEmpty()) {
                        log.debug("第{}个题目的answer字段为空，尝试从选项中生成答案", i + 1);
                        // 如果是选择题，尝试从选项中生成答案
                        if ("CHOICE".equals(questionImportVo.getType()) && itemObject.containsKey("choices")) {
                            JSONArray choices = itemObject.getJSONArray("choices");
                            StringBuilder sb = new StringBuilder();
                            for (int j = 0; j < choices.size(); j++) {
                                JSONObject choice = choices.getJSONObject(j);
                                if (choice.getBooleanValue("isCorrect")) {
                                    if (sb.length() > 0) {
                                        sb.append(",");
                                    }
                                    sb.append((char)('A' + j));
                                }
                            }
                            answer = sb.toString();
                            log.debug("为第{}个题目生成的答案为: {}", i + 1, answer);
                        } else if ("JUDGE".equals(questionImportVo.getType())) {
                            // 判断题提供默认答案
                            answer = "true";
                        } else {
                            // 其他类型题目提供空答案
                            answer = "";
                        }
                    }
                    questionImportVo.setAnswer(answer);

                    //选择题的选项
                    if ("CHOICE".equals(questionImportVo.getType())){
                        // 添加验证：检查选择题是否缺少choices字段
                        if (!itemObject.containsKey("choices")) {
                            log.warn("选择题缺少choices字段，跳过该题目: {}", questionImportVo.getTitle());
                            continue;
                        }

                        //获取选项的JSONArray
                        JSONArray choices = itemObject.getJSONArray("choices");
                        List<QuestionImportVo.ChoiceImportDto> choiceImportDtoList = new ArrayList<>();
                        for (int j = 0; j < choices.size(); j++) {
                            JSONObject choiceObj = choices.getJSONObject(j);
                            QuestionImportVo.ChoiceImportDto choiceImportDto = new QuestionImportVo.ChoiceImportDto();
                            choiceImportDto.setContent(choiceObj.getString("content"));
                            choiceImportDto.setIsCorrect(choiceObj.getBooleanValue("isCorrect"));

                            // 处理sort字段，提供默认值
                            if (choiceObj.containsKey("sort")) {
                                choiceImportDto.setSort(choiceObj.getInteger("sort"));
                            } else {
                                choiceImportDto.setSort(j); // 默认使用索引作为排序
                            }
                            choiceImportDtoList.add(choiceImportDto);
                        }
                        questionImportVo.setChoices(choiceImportDtoList);
                    }
                    questionImportVoList.add(questionImportVo);
                } catch (Exception e) {
                    log.error("解析第{}个题目时发生错误，跳过该题目: {}", i + 1, e.getMessage());
                    // 继续处理下一个题目
                }
            }

            // 添加验证：检查是否成功解析了任何题目
            if (questionImportVoList.isEmpty()) {
                throw new RuntimeException("AI返回的题目数据格式错误，无法解析任何题目！具体数据为：" + response);
            }

            return questionImportVoList;

        } catch (Exception e) {
            throw new RuntimeException("解析AI返回的JSON数据失败！响应内容为：" + response, e);
        }
    }

    /**
     * 从AI响应中提取JSON数据，增强容错能力
     */
    private String extractJsonFromResponse(String response) {
        if (response == null || response.trim().isEmpty()) {
            return null;
        }

        // 尝试多种JSON标记格式
        String[] jsonMarkers = {"```json", "```JSON", "```"};

        for (String marker : jsonMarkers) {
            int startIndex = response.indexOf(marker);
            if (startIndex != -1) {
                int contentStart = startIndex + marker.length();
                int endIndex = response.indexOf("```", contentStart);

                if (endIndex != -1) {
                    String jsonContent = response.substring(contentStart, endIndex).trim();
                    // 移除可能的多余空白和换行
                    jsonContent = jsonContent.replaceAll("^\\s+", "").replaceAll("\\s+$", "");
                    return jsonContent;
                }
            }
        }

        // 如果没有找到代码块标记，尝试直接解析整个响应
        // 检查是否以{开头，以}结尾（基本JSON对象格式）
        String trimmed = response.trim();
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            return trimmed;
        }

        // 尝试提取第一个{和最后一个}之间的内容
        int firstBrace = trimmed.indexOf('{');
        int lastBrace = trimmed.lastIndexOf('}');
        if (firstBrace != -1 && lastBrace != -1 && firstBrace < lastBrace) {
            return trimmed.substring(firstBrace, lastBrace + 1);
        }

        return null;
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
                    // 从Redis中获取该题目的查看次数
                    Double score = redisUtils.zScore(CacheConstants.POPULAR_QUESTIONS_KEY, id);
                    if (score != null) {
                        question.setViewCount(score.intValue());
                    } else {
                        question.setViewCount(0);
                    }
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