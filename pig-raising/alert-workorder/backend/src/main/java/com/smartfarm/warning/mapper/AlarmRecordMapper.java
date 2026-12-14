package com.smartfarm.warning.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartfarm.warning.entity.AlarmRecord;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface AlarmRecordMapper extends BaseMapper<AlarmRecord> {

    /**
     * 近 N 天告警趋势（按天、按等级汇总）
     */
    @Select("SELECT DATE_FORMAT(alarm_time, '%Y-%m-%d') AS day, COUNT(*) AS total, " +
            "SUM(CASE WHEN alarm_level >= 3 THEN 1 ELSE 0 END) AS serious " +
            "FROM alarm_record WHERE alarm_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) " +
            "GROUP BY DATE_FORMAT(alarm_time, '%Y-%m-%d') ORDER BY day")
    List<Map<String, Object>> selectTrend(int days);

    /**
     * 近 N 天告警等级分布
     */
    @Select("SELECT alarm_level AS level, COUNT(*) AS total FROM alarm_record " +
            "WHERE alarm_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) GROUP BY alarm_level")
    List<Map<String, Object>> selectLevelDistribution(int days);

    /**
     * 近 N 天圈舍告警排行
     */
    @Select("SELECT barn_name AS barnName, COUNT(*) AS total FROM alarm_record " +
            "WHERE alarm_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) " +
            "GROUP BY barn_name ORDER BY total DESC LIMIT 5")
    List<Map<String, Object>> selectBarnRanking(int days);
}
