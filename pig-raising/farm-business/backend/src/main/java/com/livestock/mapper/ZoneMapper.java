package com.livestock.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.livestock.entity.Zone;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ZoneMapper extends BaseMapper<Zone> {

    /**
     * 按在栏畜禽数量刷新分区当前存栏
     */
    @Update("UPDATE zone SET current_stock = (" +
            "SELECT COUNT(*) FROM livestock WHERE zone_id = #{zoneId} AND status = 'ACTIVE' AND deleted = 0" +
            ") WHERE id = #{zoneId}")
    void refreshStock(@Param("zoneId") Long zoneId);
}
