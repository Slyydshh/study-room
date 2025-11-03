package com.ik.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ik.exam.entity.AnswerRecord;
import com.ik.exam.entity.ExamRecord;
import com.ik.exam.entity.Paper;
import com.ik.exam.mapper.AnswerRecordMapper;
import com.ik.exam.mapper.ExamRecordMapper;
import com.ik.exam.service.ExamRecordService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ik.exam.service.PaperService;
import com.ik.exam.vo.ExamRankingVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;
import org.springframework.web.bind.annotation.CrossOrigin;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 考试记录Service实现类
 * 实现考试记录相关的业务逻辑
 */
@CrossOrigin
@Slf4j
@Service
public class ExamRecordServiceImpl extends ServiceImpl<ExamRecordMapper, ExamRecord> implements ExamRecordService {
    @Autowired
    private PaperService paperService;
    @Autowired
    private AnswerRecordMapper answerRecordMapper;
    @Autowired
    private ExamRecordMapper examRecordMapper;

    /**
     * 考试记录分页查询
     * @param examRecordPage
     * @param studentName
     * @param status
     * @param startDate
     * @param endDate
     */


    @Override
    public void pageExamRecords(Page<ExamRecord> examRecordPage, String studentName, Integer status, String startDate, String endDate) {
        LambdaQueryWrapper<ExamRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(!ObjectUtils.isEmpty(studentName), ExamRecord::getStudentName, studentName);
        if (!ObjectUtils.isEmpty(status)) {
            String strStatus = switch (status) {
                case 0 -> "进行中";
                case 1 -> "已完成";
                case 2 -> "已批阅";
                default -> null;
            };
            queryWrapper.eq(ExamRecord::getStatus, strStatus);
        }
        //开始时间大于等于传入的开始时间
        queryWrapper.ge(!ObjectUtils.isEmpty(startDate), ExamRecord::getStartTime, startDate);
        //结束时间小于等于传入的结束时间
        queryWrapper.le(!ObjectUtils.isEmpty(endDate), ExamRecord::getEndTime, endDate);
        //对考试记录的分页查询
        page(examRecordPage, queryWrapper);
        //查看考试记录的所以试卷对象
        if (ObjectUtils.isEmpty(examRecordPage.getRecords())) {
            log.debug("考试记录为空,无需查询对应试卷信息");
            return;
        }
        List<Integer> paperIds = examRecordPage.getRecords().stream().map(ExamRecord::getExamId).collect(Collectors.toList());
        List<Paper>  papers = paperService.listByIds(paperIds);
        Map<Long, Paper> paperMap = papers.stream().collect(Collectors.toMap(Paper::getId,p -> p));
        //填充考试记录的试卷信息
        examRecordPage.getRecords().forEach(e ->e.setPaper(paperMap.get(e.getExamId().longValue())));
    }
    /**
     * 删除考试记录
     * @param id
     */
    @Override
    public void removeExamRecordById(Integer id) {
        //前置校验
        ExamRecord examRecord = getById(id);
        if (examRecord == null) {
            log.debug("id={}的考试记录已经被删除了",id);
            return;
        }
        if ("进行中".equals(examRecord.getStatus())) {
            throw new RuntimeException("id=%s的考试记录状态为：进行中 无法删除！".formatted(id));
        }
        //删除自身
        removeById(id);
        //删除子数据
        answerRecordMapper.delete(new LambdaQueryWrapper<AnswerRecord>().eq(AnswerRecord::getExamRecordId,id));
    }
    /**
     * 查询考试记录排行榜
     * @param paperId
     * @param limit
     */
    @Override
    public List<ExamRankingVO> rankList(Integer paperId, Integer limit) {
        List<ExamRankingVO> rankingVOS = examRecordMapper.queryRank(paperId, limit);
        return rankingVOS;
    }
}