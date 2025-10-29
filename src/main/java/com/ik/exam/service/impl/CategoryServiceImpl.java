package com.ik.exam.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ik.exam.entity.Category;
import com.ik.exam.entity.Question;
import com.ik.exam.mapper.CategoryMapper;
import com.ik.exam.service.CategoryService;
import com.ik.exam.service.QuestionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@Slf4j
@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Autowired
    private QuestionService questionService;

    @Override
    public List<Category> findAll() {
        List<Category> list = this.list();
        for (Category category : list) {
            LambdaQueryWrapper<Question> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(Question::getCategoryId, category.getId());
            Long count = questionService.count(queryWrapper);
            category.setCount(count);
        }
        return list;
    }

    @Override
    public List<Category> findAllByTree() {
        List<Category> list = this.list();
        for (Category category : list) {
            LambdaQueryWrapper<Question> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(Question::getCategoryId, category.getId());
            Long count = questionService.count(queryWrapper);
            category.setCount(count);
        }

        Map<Long, List<Category>> collect = list.stream().collect(Collectors.groupingBy(Category::getParentId));
        log.info("collect: {}", collect);

        // 筛选分类信息,  一级分类
        List<Category> parentsCategory = list.stream().filter(category -> category.getParentId() == 0).collect(Collectors.toList());

        parentsCategory.forEach(category -> {
            List<Category> children = collect.getOrDefault(category.getId(), new ArrayList<>());
            category.setChildren(children);
            category.setCount(category.getCount() + (Long) children.stream().mapToLong(Category::getCount).sum());
        });




        return parentsCategory;
    }
}