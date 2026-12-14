package com.pigraising.systembase.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pigraising.systembase.dto.ConfigUpdateRequest;
import com.pigraising.systembase.entity.SysConfig;
import com.pigraising.systembase.mapper.SysConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统基础配置读写
 */
@Service
@RequiredArgsConstructor
public class SysConfigService {

    public static final String OPERATOR_SYSTEM = "system";

    private final SysConfigMapper sysConfigMapper;

    /**
     * 配置项列表，按 id 正序，前端配置表单与说明表格共用
     */
    public List<SysConfig> list() {
        return sysConfigMapper.selectList(Wrappers.<SysConfig>lambdaQuery().orderByAsc(SysConfig::getId));
    }

    public SysConfig findById(Long id) {
        return sysConfigMapper.selectById(id);
    }

    /**
     * 更新单个配置项
     *
     * @return 更新后的配置项，配置项不存在返回 null
     */
    public SysConfig update(ConfigUpdateRequest request) {
        SysConfig config = sysConfigMapper.selectById(request.getId());
        if (config == null) {
            return null;
        }
        applyUpdate(config, request);
        return config;
    }

    /**
     * 批量更新配置项，页面「保存配置」一次提交全部可编辑项
     *
     * @return 实际更新的条数
     */
    public int updateBatch(List<ConfigUpdateRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return 0;
        }
        int updated = 0;
        for (ConfigUpdateRequest request : requests) {
            if (update(request) != null) {
                updated++;
            }
        }
        return updated;
    }

    private void applyUpdate(SysConfig config, ConfigUpdateRequest request) {
        config.setConfigValue(request.getConfigValue());
        config.setUpdatedBy(StringUtils.hasText(request.getUpdatedBy()) ? request.getUpdatedBy() : OPERATOR_SYSTEM);
        config.setUpdatedAt(LocalDateTime.now());
        sysConfigMapper.updateById(config);
    }
}
