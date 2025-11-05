package com.ik.exam.service;

import com.ik.exam.entity.ExamRecord;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ik.exam.vo.StartExamVo;
import com.ik.exam.vo.SubmitAnswerVo;

import java.util.List;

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

    /**
     * 提交考试记录业务
     * @param examRecordId
     * @param answers
     */
    void submitExam(Integer examRecordId, List<SubmitAnswerVo> answers) throws InterruptedException;

    /**
     * AI智能判卷功能
     * @param examRecordId
     * @return
     */
    ExamRecord gradeExam(Integer examRecordId) throws InterruptedException;
}
 