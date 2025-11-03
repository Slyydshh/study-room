package com.ik.exam.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ik.exam.entity.PaperQuestion;
import com.ik.exam.mapper.PaperQuestionMapper;
import com.ik.exam.service.PaperQuestionService;
import org.springframework.stereotype.Service;

@Service
public class PaperQuestionServiceImpl extends ServiceImpl<PaperQuestionMapper, PaperQuestion> implements PaperQuestionService{

}
