package com.pigraising.alertworkorder.controller;

import com.pigraising.alertworkorder.common.Result;
import com.pigraising.alertworkorder.entity.PushChannel;
import com.pigraising.alertworkorder.service.PushChannelService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 告警推送渠道
 */
@RestController
@RequestMapping("/push/channels")
@RequiredArgsConstructor
public class PushChannelController {

    private final PushChannelService pushChannelService;

    @GetMapping
    public Result<List<PushChannel>> list() {
        return Result.success(pushChannelService.listChannels());
    }

    /**
     * 启用 / 停用渠道：无需请求体，直接取反当前状态
     */
    @PutMapping("/{id}/toggle")
    public Result<PushChannel> toggle(@PathVariable Long id) {
        PushChannel channel = pushChannelService.toggle(id);
        if (channel == null) {
            return Result.error(404, "推送渠道不存在：" + id);
        }
        return Result.success(channel);
    }

    /**
     * 测试推送：刷新最近推送时间作为留痕，不接真实网关
     */
    @PostMapping("/{id}/test")
    public Result<PushChannel> test(@PathVariable Long id) {
        PushChannel channel = pushChannelService.testPush(id);
        if (channel == null) {
            return Result.error(404, "推送渠道不存在：" + id);
        }
        return Result.success("测试推送已发送", channel);
    }
}
