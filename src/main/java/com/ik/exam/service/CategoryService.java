package com.ik.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ik.exam.entity.Category;

import java.util.List;

public interface CategoryService extends IService<Category> {


    /**
     * 查询所有分类
     * @return
     */
    List<Category> findAll();

    /**
     * 查询所有-分类树
     * @return
     */
    List<Category> findAllByTree();
}