package com.ik.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ik.exam.entity.ExamRecord;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ik.exam.vo.ExamRankingVO;

import java.util.List;

/**
 * 考试记录Service接口
 * 定义考试记录相关的业务方法
 */
public interface ExamRecordService extends IService<ExamRecord> {
    /**
     * 考试记录分页查询
     */
    void pageExamRecords(Page<ExamRecord> examRecordPage, String studentName, Integer status, String startDate, String endDate);

    /**
     * 删除考试记录
     * @param id
     */
    void removeExamRecordById(Integer id);

    /**
     * 查询排行榜功能
     * @param paperId
     * @param limit
     * @return
     */
    List<ExamRankingVO> rankList(Integer paperId, Integer limit);
} 