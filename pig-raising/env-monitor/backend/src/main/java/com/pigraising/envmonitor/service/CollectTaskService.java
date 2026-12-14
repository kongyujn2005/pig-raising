package com.pigraising.envmonitor.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pigraising.envmonitor.entity.CollectTask;
import com.pigraising.envmonitor.mapper.CollectTaskMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 采集任务查询与启停
 */
@Service
@RequiredArgsConstructor
public class CollectTaskService {

    public static final String STATUS_RUNNING = "运行中";
    public static final String STATUS_PAUSED = "已暂停";

    private final CollectTaskMapper collectTaskMapper;

    public List<CollectTask> listTasks() {
        return collectTaskMapper.selectList(Wrappers.<CollectTask>lambdaQuery().orderByAsc(CollectTask::getId));
    }

    /**
     * 更新任务状态：status 为空时在「运行中 / 已暂停」之间切换
     *
     * @return 更新后的任务，任务不存在返回 null
     */
    public CollectTask updateStatus(Long id, String status) {
        CollectTask task = collectTaskMapper.selectById(id);
        if (task == null) {
            return null;
        }
        String nextStatus = StringUtils.hasText(status)
                ? status
                : (STATUS_RUNNING.equals(task.getStatus()) ? STATUS_PAUSED : STATUS_RUNNING);
        task.setStatus(nextStatus);
        collectTaskMapper.updateById(task);
        return task;
    }
}
