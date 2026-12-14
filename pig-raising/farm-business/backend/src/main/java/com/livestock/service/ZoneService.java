package com.livestock.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.BusinessException;
import com.livestock.entity.Livestock;
import com.livestock.entity.Zone;
import com.livestock.mapper.LivestockMapper;
import com.livestock.mapper.ZoneMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ZoneService {

    private final ZoneMapper zoneMapper;
    private final LivestockMapper livestockMapper;

    public Page<Zone> page(long current, long size, Long barnId, String keyword) {
        LambdaQueryWrapper<Zone> wrapper = new LambdaQueryWrapper<>();
        if (barnId != null) {
            wrapper.eq(Zone::getBarnId, barnId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Zone::getZoneNo, keyword).or().like(Zone::getLocation, keyword));
        }
        wrapper.orderByAsc(Zone::getBarnId).orderByAsc(Zone::getZoneNo);
        return zoneMapper.selectPage(new Page<>(current, size), wrapper);
    }

    public List<Zone> list(Long barnId) {
        LambdaQueryWrapper<Zone> wrapper = new LambdaQueryWrapper<>();
        if (barnId != null) {
            wrapper.eq(Zone::getBarnId, barnId);
        }
        wrapper.orderByAsc(Zone::getZoneNo);
        return zoneMapper.selectList(wrapper);
    }

    public void create(Zone zone) {
        checkZoneNo(zone.getBarnId(), zone.getZoneNo(), null);
        zone.setCurrentStock(0);
        zoneMapper.insert(zone);
    }

    public void update(Zone zone) {
        Zone exist = zone.getId() == null ? null : zoneMapper.selectById(zone.getId());
        if (exist == null) {
            throw new BusinessException("分区不存在");
        }
        checkZoneNo(zone.getBarnId(), zone.getZoneNo(), zone.getId());
        // 容量校验：容量不能小于当前存栏量
        if (zone.getCapacity() != null && exist.getCurrentStock() != null
                && exist.getCurrentStock() > zone.getCapacity()) {
            throw new BusinessException("分区容量不能小于当前存栏量（" + exist.getCurrentStock() + "）");
        }
        // 当前存栏由畜禽档案自动统计，不允许手工修改
        zone.setCurrentStock(null);
        zoneMapper.updateById(zone);
    }

    public void delete(Long id) {
        Long count = livestockMapper.selectCount(new LambdaQueryWrapper<Livestock>()
                .eq(Livestock::getZoneId, id)
                .eq(Livestock::getStatus, "ACTIVE"));
        if (count != null && count > 0) {
            throw new BusinessException("该分区存在在栏畜禽，无法删除");
        }
        zoneMapper.deleteById(id);
    }

    private void checkZoneNo(Long barnId, String zoneNo, Long excludeId) {
        LambdaQueryWrapper<Zone> wrapper = new LambdaQueryWrapper<Zone>()
                .eq(Zone::getBarnId, barnId)
                .eq(Zone::getZoneNo, zoneNo)
                .ne(excludeId != null, Zone::getId, excludeId);
        if (zoneMapper.selectCount(wrapper) > 0) {
            throw new BusinessException("同一栏舍下分区编号已存在");
        }
    }
}
