package com.ik.exam.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ik.exam.entity.AnswerRecord;
import com.ik.exam.mapper.AnswerRecordMapper;
import com.ik.exam.service.AnswerRecordService;
import org.springframework.stereotype.Service;

/**
 * 答题记录业务实现类
 */
@Service
public class AnswerRecordServiceImpl extends ServiceImpl<AnswerRecordMapper, AnswerRecord>
        implements AnswerRecordService {
}
