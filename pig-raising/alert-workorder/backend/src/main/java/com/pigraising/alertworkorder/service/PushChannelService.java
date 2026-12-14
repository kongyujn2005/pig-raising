package com.pigraising.alertworkorder.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pigraising.alertworkorder.entity.PushChannel;
import com.pigraising.alertworkorder.mapper.PushChannelMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 推送渠道查询、启停与测试推送
 */
@Service
@RequiredArgsConstructor
public class PushChannelService {

    private final PushChannelMapper pushChannelMapper;

    public List<PushChannel> listChannels() {
        return pushChannelMapper.selectList(Wrappers.<PushChannel>lambdaQuery().orderByAsc(PushChannel::getId));
    }

    /**
     * 切换渠道启用状态
     *
     * @return 更新后的渠道，渠道不存在返回 null
     */
    public PushChannel toggle(Long id) {
        PushChannel channel = pushChannelMapper.selectById(id);
        if (channel == null) {
            return null;
        }
        channel.setEnabled(!Boolean.TRUE.equals(channel.getEnabled()));
        pushChannelMapper.updateById(channel);
        return channel;
    }

    /**
     * 测试推送：课程设计阶段不接真实短信/语音网关，仅刷新最近推送时间作为留痕
     *
     * @return 更新后的渠道，渠道不存在返回 null
     */
    public PushChannel testPush(Long id) {
        PushChannel channel = pushChannelMapper.selectById(id);
        if (channel == null) {
            return null;
        }
        channel.setLastPushTime(LocalDateTime.now());
        pushChannelMapper.updateById(channel);
        return channel;
    }
}
