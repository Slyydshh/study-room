package com.ik.exam.service;

import com.ik.exam.entity.ExamRecord;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ik.exam.vo.StartExamVo;

/**
 * 考试服务接口
 */
public interface ExamService extends IService<ExamRecord> {
    /**
     * 获取考试详情的业务
     */
    ExamRecord getExamRecordDetail(Integer examId);

    /**
     * 创建和保存考试记录业务(开始考试)
     * @param startExamVo
     * @return
     */
    ExamRecord saveExam(StartExamVo startExamVo);
} 
 