package com.ik.exam.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ik.exam.entity.Category;
import com.ik.exam.entity.Question;
import com.ik.exam.mapper.CategoryMapper;
import com.ik.exam.mapper.QuestionMapper;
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
    @Autowired
    private QuestionMapper questionMapper;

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

    @Override
    public void addCategory(Category category) {
        // 当前父分类下面不能存在同名的子分类
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Category::getParentId, category.getParentId())
                .eq(Category::getName, category.getName());
        Long count = this.count(queryWrapper);
        if (count > 0) {
            throw new RuntimeException("同级分类下已存在相同名称的分类,添加失败");
        }
        this.save(category);


    }

    @Override
    public void updateCategory(Category category) {
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Category::getParentId, category.getParentId())
                .eq(Category::getName, category.getName())
                .ne(Category::getId, category.getId()); // 排除自身

        Long count = this.count(queryWrapper);
        if (count > 0) {
            throw new RuntimeException("同级分类下已存在相同名称的分类,添加失败");
        }
        this.updateById(category);


    }

    @Override
    public void deleteCategory(Long id) {
        Category category = this.getById(id);
        if (category == null) {
            throw new RuntimeException("分类不存在");
        }
        if (category.getParentId() == 0) {
            throw new RuntimeException("不能删除一级分类");
        }


        LambdaQueryWrapper<Question> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Question::getCategoryId, id);
        Long count = questionMapper.selectCount(queryWrapper);// 获取该分类下的题目数量,不是Category
        if (count > 0) {
            throw new RuntimeException("该分类下有子分类,请先删除子分类");
        }
        removeById(id);
        questionService.remove(
            new LambdaQueryWrapper<Question>()
                .eq(Question::getCategoryId, id)
        );
        log.info("删除分类: {}", category);
        log.info("删除分类下的题目: {}", id);


    }
}