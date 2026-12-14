package com.livestock.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.BusinessException;
import com.livestock.entity.Barn;
import com.livestock.entity.Zone;
import com.livestock.mapper.BarnMapper;
import com.livestock.mapper.ZoneMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BarnService {

    private final BarnMapper barnMapper;
    private final ZoneMapper zoneMapper;

    public Page<Barn> page(long current, long size, String keyword, String status, String category) {
        LambdaQueryWrapper<Barn> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Barn::getBarnNo, keyword)
                    .or().like(Barn::getName, keyword)
                    .or().like(Barn::getManager, keyword));
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(Barn::getStatus, status);
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(Barn::getCategory, category);
        }
        wrapper.orderByDesc(Barn::getCreateTime);
        return barnMapper.selectPage(new Page<>(current, size), wrapper);
    }

    public List<Barn> list(String category) {
        return barnMapper.selectList(new LambdaQueryWrapper<Barn>()
                .eq(StringUtils.hasText(category), Barn::getCategory, category)
                .orderByAsc(Barn::getBarnNo));
    }

    public void create(Barn barn) {
        checkBarnNo(barn.getBarnNo(), null);
        if (!StringUtils.hasText(barn.getStatus())) {
            barn.setStatus("ENABLED");
        }
        barnMapper.insert(barn);
    }

    public void update(Barn barn) {
        if (barn.getId() == null || barnMapper.selectById(barn.getId()) == null) {
            throw new BusinessException("栏舍不存在");
        }
        checkBarnNo(barn.getBarnNo(), barn.getId());
        barnMapper.updateById(barn);
    }

    public void delete(Long id) {
        Long zoneCount = zoneMapper.selectCount(new LambdaQueryWrapper<Zone>().eq(Zone::getBarnId, id));
        if (zoneCount != null && zoneCount > 0) {
            throw new BusinessException("该栏舍下存在分区，无法删除");
        }
        barnMapper.deleteById(id);
    }

    private void checkBarnNo(String barnNo, Long excludeId) {
        LambdaQueryWrapper<Barn> wrapper = new LambdaQueryWrapper<Barn>()
                .eq(Barn::getBarnNo, barnNo)
                .ne(excludeId != null, Barn::getId, excludeId);
        if (barnMapper.selectCount(wrapper) > 0) {
            throw new BusinessException("栏舍编号已存在");
        }
    }
}
