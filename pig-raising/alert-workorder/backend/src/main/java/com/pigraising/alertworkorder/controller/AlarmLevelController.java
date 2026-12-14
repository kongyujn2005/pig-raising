package com.pigraising.alertworkorder.controller;

import com.pigraising.alertworkorder.common.Result;
import com.pigraising.alertworkorder.dto.AlarmLevelUpdateRequest;
import com.pigraising.alertworkorder.entity.AlarmLevel;
import com.pigraising.alertworkorder.service.AlarmLevelService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 告警等级
 */
@RestController
@RequestMapping("/alarm/levels")
@RequiredArgsConstructor
public class AlarmLevelController {

    private final AlarmLevelService alarmLevelService;

    @GetMapping
    public Result<List<AlarmLevel>> list() {
        return Result.success(alarmLevelService.listLevels());
    }

    /**
     * 更新等级，请求体 {"name":"严重","color":"#F56C6C","responseMinutes":15,"escalateCondition":"15分钟未响应升级","sortNo":3}
     */
    @PutMapping("/{id}")
    public Result<AlarmLevel> update(@PathVariable Long id,
                                     @Valid @RequestBody AlarmLevelUpdateRequest request) {
        AlarmLevel level = alarmLevelService.updateLevel(id, request);
        if (level == null) {
            return Result.error(404, "告警等级不存在：" + id);
        }
        return Result.success(level);
    }
}
