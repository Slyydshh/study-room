package com.ik.exam.mapper;


import com.ik.exam.entity.ExamRecord;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * @description 针对表【exam_record(考试记录表)】的数据库操作Mapper
 */
@Mapper
public interface ExamRecordMapper extends BaseMapper<ExamRecord> {

} 