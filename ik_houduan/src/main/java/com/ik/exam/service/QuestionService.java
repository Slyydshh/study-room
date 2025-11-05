package com.ik.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ik.exam.entity.Question;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ik.exam.vo.AiGenerateRequestVo;
import com.ik.exam.vo.QuestionImportVo;
import com.ik.exam.vo.QuestionQueryVo;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * 题目业务服务接口 - 定义题目相关的业务逻辑
 * 
 * Spring Boot三层架构教学要点：
 * 1. Service层：业务逻辑层，位于Controller和Mapper之间
 * 2. 接口设计：定义业务方法规范，便于不同实现类的切换
 * 3. 继承IService：使用MyBatis Plus提供的通用服务接口，减少重复代码
 * 4. 事务管理：Service层是事务的边界，复杂业务操作应该加@Transactional
 * 5. 业务封装：将复杂的数据操作封装成有业务意义的方法
 * 
 * MyBatis Plus教学：
 * - IService<T>：提供基础的CRUD方法（save、update、remove、list等）
 * - 自定义方法：在接口中定义特定业务需求的方法
 * - 实现类：继承ServiceImpl<Mapper, Entity>并实现自定义业务方法
 * 
 * 设计原则：
 * - 单一职责：专门处理题目相关的业务逻辑
 * - 开闭原则：通过接口定义，便于扩展新的实现
 * - 依赖倒置：Controller依赖接口而不是具体实现
 * 
 * @author 智能学习平台开发团队
 * @version 1.0
 */
public interface QuestionService extends IService<Question> {


    /**
     * 分页查询题目列表 方案二 进行分步查询
     * 功能：根据查询条件分页查询题目信息
     * */
    void queryQuestionListByPage(Page<Question> questionPage, QuestionQueryVo questionQueryVo);

    /**
     * 分页查询题目列表 方案三 java代码进行处理
     * @param questionPage 分页对象
     * @param questionQueryVo 查询条件对象
     * */
    void queryQuestionListByStream(Page<Question> questionPage, QuestionQueryVo questionQueryVo);

    /**
     * 根据ID查询题目详情
     * @param id 题目ID
     * @return 题目对象
    */
    Question getQuestionById(Long id);

    //保存题目信息
    void saveQuestion(Question question);

    //更新题目信息
    void updateQuestion(Question question);

    //删除题目信息
    void removeQuestion(Long id);

    //查询热门题目
    List<Question> getPopularQuestions(Integer size);

    /**
     * 根据文件生成预览数据集合
     * @param file
     * @return
     */
    List<QuestionImportVo> previceExcel(MultipartFile file) throws IOException;

    /**
     * 批量导入的题目信息
     * @param questions
     * @return
     */
    String importQuestions(List<QuestionImportVo> questions);

    /**
     * ai批量土木生成
     * @param request  生成题目的参数
     * @return  题目的预览数据
     */
    List<QuestionImportVo> aiGenerateQuestions(AiGenerateRequestVo request) throws InterruptedException;

}