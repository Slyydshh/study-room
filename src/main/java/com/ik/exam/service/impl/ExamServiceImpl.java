package com.ik.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ik.exam.entity.AnswerRecord;
import com.ik.exam.entity.ExamRecord;
import com.ik.exam.entity.Paper;
import com.ik.exam.entity.Question;
import com.ik.exam.mapper.AnswerRecordMapper;
import com.ik.exam.mapper.ExamRecordMapper;
import com.ik.exam.service.ExamService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ik.exam.service.PaperService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import java.util.List;
import java.util.stream.Collectors;


/**
 * 考试服务实现类
 */
@Service
@Slf4j
public class ExamServiceImpl extends ServiceImpl<ExamRecordMapper, ExamRecord> implements ExamService {

    @Autowired
    private PaperService paperService;
    @Autowired
    private AnswerRecordMapper answerRecordMapper;
    /**
     * 获取考试详情
     * @param examId
     * @return
     */
    @Override
    public ExamRecord getExamRecordDetail(Integer examId) {
        ExamRecord examRecord = getById(examId);
        if (examRecord != null){
            throw new RuntimeException("考试记录已经被删除，请重新考试");
        }
        // todo  获取试卷信息检查paperINfo方法调用是否正确
        Paper paper = paperService.getPaperInfo(examRecord.getExamId());
        examRecord.setPaper(paper);
        LambdaQueryWrapper<AnswerRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AnswerRecord::getExamRecordId, examId);
        List<AnswerRecord> answerRecords = answerRecordMapper.selectList(queryWrapper);
        if (!ObjectUtils.isEmpty(answerRecords)){
           List<Long> questionIds = paper.getQuestions().stream().map(Question::getId)
                   .collect(Collectors.toList());
           answerRecords.sort((a1, a2) ->{
               int a1index = questionIds.indexOf(a1.getQuestionId());
               int a2index = questionIds.indexOf(a2.getQuestionId());
               return Integer.compare(a1index, a2index);
            });
        }
        examRecord.setAnswerRecords(answerRecords);
        return examRecord;
    }
}