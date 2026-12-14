package com.smartfarm.warning.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartfarm.warning.entity.SensorData;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface SensorDataMapper extends BaseMapper<SensorData> {

    /**
     * 查询每个设备的最新一条采集数据
     */
    @Select("<script>" +
            "SELECT d.id, d.device_code, d.barn_id, d.metric, d.metric_name, d.value, d.unit, d.collect_time " +
            "FROM sensor_data d INNER JOIN (" +
            "  SELECT device_code, MAX(id) AS max_id FROM sensor_data " +
            "  <where><if test='barnId != null'>barn_id = #{barnId}</if></where>" +
            "  GROUP BY device_code" +
            ") t ON d.id = t.max_id ORDER BY d.barn_id, d.id" +
            "</script>")
    List<Map<String, Object>> selectLatestByBarn(@Param("barnId") Long barnId);
}
