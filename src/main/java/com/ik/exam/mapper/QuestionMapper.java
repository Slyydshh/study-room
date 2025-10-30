package com.ik.exam.mapper;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ik.exam.entity.Question;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ik.exam.vo.QuestionQueryVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 题目Mapper接口
 * 继承MyBatis Plus的BaseMapper，提供基础的CRUD操作
 */
@Mapper
public interface QuestionMapper extends BaseMapper<Question> {

    //List<定义一个实体类 categoryId count || Map category_id = 14 , count =1>
    @Select("select category_id, count(*) from questions where is_deleted = 0 GROUP BY category_id;")
    List<Map<String,Long>> selectCategoryQuestionCount();

    /**
     * 根据试卷ID查询题目信息
     * @param paperId
     * @return
     */
    List<Question> getQuestionsByPaperId(Integer paperId);

    IPage<Question> selectQuestionPage(IPage<Question> page, @Param("queryVo") QuestionQueryVo queryVo);


} 