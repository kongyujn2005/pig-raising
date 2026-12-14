package com.pigraising.statreport.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pigraising.statreport.entity.ReportTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 报表任务表 Mapper（MyBatis-Plus 已提供基础 CRUD）。
 */
@Mapper
public interface ReportTaskMapper extends BaseMapper<ReportTask> {
}
