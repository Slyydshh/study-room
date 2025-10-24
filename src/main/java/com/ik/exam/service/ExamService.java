package com.ik.exam.service;

import com.ik.exam.entity.ExamRecord;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 考试服务接口
 */
public interface ExamService extends IService<ExamRecord> {
    /**
     * 获取考试详情的业务
     */
    ExamRecord getExamRecordDetail(Integer examId);

} 
 