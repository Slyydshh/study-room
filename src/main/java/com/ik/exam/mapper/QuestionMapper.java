package com.ik.exam.mapper;


import com.ik.exam.entity.Question;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 题目Mapper接口
 * 继承MyBatis Plus的BaseMapper，提供基础的CRUD操作
 */
@Mapper
public interface QuestionMapper extends BaseMapper<Question> {

    /**
     * 根据试卷ID查询题目信息
     * @param paperId
     * @return
     */
    List<Question> getQuestionsByPaperId(Integer paperId);

} 