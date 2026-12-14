package com.pigraising.statreport.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pigraising.statreport.entity.EnergyDaily;
import org.apache.ibatis.annotations.Mapper;

/**
 * 能耗日汇总 Mapper。
 */
@Mapper
public interface EnergyDailyMapper extends BaseMapper<EnergyDaily> {
}
