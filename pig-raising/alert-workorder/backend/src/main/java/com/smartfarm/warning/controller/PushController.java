package com.smartfarm.warning.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartfarm.warning.common.BusinessException;
import com.smartfarm.warning.common.PageResult;
import com.smartfarm.warning.common.Result;
import com.smartfarm.warning.dto.ChannelUpdateDTO;
import com.smartfarm.warning.entity.AlarmPushLog;
import com.smartfarm.warning.entity.PushChannel;
import com.smartfarm.warning.mapper.AlarmPushLogMapper;
import com.smartfarm.warning.mapper.PushChannelMapper;
import com.smartfarm.warning.service.AlarmPushService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 多渠道告警推送：通道配置与推送日志
 */
@RestController
@RequestMapping("/push")
@RequiredArgsConstructor
public class PushController {

    private final PushChannelMapper channelMapper;
    private final AlarmPushLogMapper pushLogMapper;
    private final AlarmPushService pushService;

    @GetMapping("/channels")
    public Result<List<PushChannel>> channels() {
        return Result.success(channelMapper.selectList(
                new LambdaQueryWrapper<PushChannel>().orderByAsc(PushChannel::getId)));
    }

    @PutMapping("/channels/{id}")
    public Result<PushChannel> updateChannel(@PathVariable Long id,
                                             @RequestBody ChannelUpdateDTO dto) {
        PushChannel channel = channelMapper.selectById(id);
        if (channel == null) {
            throw new BusinessException("推送通道不存在");
        }
        if (dto.getEnabled() != null) {
            channel.setEnabled(dto.getEnabled());
        }
        if (dto.getReceiver() != null) {
            channel.setReceiver(dto.getReceiver());
        }
        if (dto.getMinLevel() != null) {
            if (dto.getMinLevel() < 1 || dto.getMinLevel() > 4) {
                throw new BusinessException("最低触发告警等级必须在 1~4 之间");
            }
            channel.setMinLevel(dto.getMinLevel());
        }
        channelMapper.updateById(channel);
        return Result.success(channel);
    }

    @GetMapping("/logs")
    public Result<PageResult<AlarmPushLog>> logs(@RequestParam(defaultValue = "1") long page,
                                                 @RequestParam(defaultValue = "10") long size,
                                                 @RequestParam(required = false) Long alarmId,
                                                 @RequestParam(required = false) String channel,
                                                 @RequestParam(required = false) Integer pushStatus,
                                                 @RequestParam(required = false) String keyword) {
        Page<AlarmPushLog> p = pushLogMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<AlarmPushLog>()
                        .eq(alarmId != null, AlarmPushLog::getAlarmId, alarmId)
                        .eq(channel != null && !channel.isEmpty(), AlarmPushLog::getChannel, channel)
                        .eq(pushStatus != null, AlarmPushLog::getPushStatus, pushStatus)
                        .and(keyword != null && !keyword.isEmpty(), w -> w
                                .like(AlarmPushLog::getAlarmNo, keyword)
                                .or().like(AlarmPushLog::getReceiver, keyword))
                        .orderByDesc(AlarmPushLog::getPushTime)
                        .orderByDesc(AlarmPushLog::getId));
        return Result.success(new PageResult<>(p.getTotal(), p.getRecords()));
    }

    @PostMapping("/logs/{id}/resend")
    public Result<AlarmPushLog> resend(@PathVariable Long id) {
        return Result.success(pushService.resend(id));
    }
}
