package com.ik.exam.mapper;

import com.ik.exam.entity.Category;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface CategoryMapper extends BaseMapper<Category> {
    // /**
    //  * 查询所有分类
    //  * @return
    //  */
    // @Select("select category_id , count(*) from questions where is_delete = 0 group by category_id")
    // List<Map<String,Long>> findAll();
}