package com.pigraising.alertworkorder.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pigraising.alertworkorder.dto.AlarmLevelUpdateRequest;
import com.pigraising.alertworkorder.entity.AlarmLevel;
import com.pigraising.alertworkorder.mapper.AlarmLevelMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 告警等级查询与维护
 */
@Service
@RequiredArgsConstructor
public class AlarmLevelService {

    private final AlarmLevelMapper alarmLevelMapper;

    public List<AlarmLevel> listLevels() {
        return alarmLevelMapper.selectList(Wrappers.<AlarmLevel>lambdaQuery()
                .orderByAsc(AlarmLevel::getSortNo)
                .orderByAsc(AlarmLevel::getId));
    }

    /**
     * 更新告警等级的颜色、响应时限与升级条件
     *
     * @return 更新后的等级，等级不存在返回 null
     */
    public AlarmLevel updateLevel(Long id, AlarmLevelUpdateRequest request) {
        AlarmLevel level = alarmLevelMapper.selectById(id);
        if (level == null) {
            return null;
        }
        if (StringUtils.hasText(request.getName())) {
            level.setName(request.getName());
        }
        level.setColor(request.getColor());
        level.setResponseMinutes(request.getResponseMinutes());
        if (StringUtils.hasText(request.getEscalateCondition())) {
            level.setEscalateCondition(request.getEscalateCondition());
        }
        if (request.getSortNo() != null) {
            level.setSortNo(request.getSortNo());
        }
        alarmLevelMapper.updateById(level);
        return level;
    }
}
