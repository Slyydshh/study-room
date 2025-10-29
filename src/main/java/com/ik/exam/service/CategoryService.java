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

    /**
     * 添加分类
     * @param category
     */
    void addCategory(Category category);

    /**
     * 修改分类
     * @param category
     */
    void updateCategory(Category category);

    /**
     * 删除分类
     * @param id
     */
    void deleteCategory(Long id);
}