package com.ik.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ik.exam.entity.ExamRecord;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 考试记录Service接口
 * 定义考试记录相关的业务方法
 */
public interface ExamRecordService extends IService<ExamRecord> {
    /**
     * 考试记录分页查询
     */
    void pageExamRecords(Page<ExamRecord> examRecordPage, String studentName, Integer status, String startDate, String endDate);


} 