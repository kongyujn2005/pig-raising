package com.mes.device.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mes.common.AuthContext;
import com.mes.common.BizException;
import com.mes.common.QueryHelper;
import com.mes.common.Result;
import com.mes.device.entity.DeviceAlarm;
import com.mes.device.mapper.DeviceAlarmMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 设备异常报警：查询、处理
 */
@RestController
@RequestMapping("/alarm")
public class AlarmController {

    private final DeviceAlarmMapper alarmMapper;

    public AlarmController(DeviceAlarmMapper alarmMapper) {
        this.alarmMapper = alarmMapper;
    }

    @GetMapping("/page")
    public Result<IPage<DeviceAlarm>> page(@RequestParam Map<String, Object> params) {
        QueryWrapper<DeviceAlarm> wrapper = QueryHelper.wrapper(params,
                java.util.Collections.<String>emptySet());
        wrapper.orderByDesc("alarm_time");
        return Result.ok(alarmMapper.selectPage(QueryHelper.page(params), wrapper));
    }

    /** 未处理报警数量（看板角标） */
    @GetMapping("/unhandled-count")
    public Result<Long> unhandledCount() {
        return Result.ok(alarmMapper.selectCount(new QueryWrapper<DeviceAlarm>().eq("handled", 0)));
    }

    @GetMapping("/active")
    public Result<List<DeviceAlarm>> active() {
        return Result.ok(alarmMapper.selectList(new QueryWrapper<DeviceAlarm>()
                .eq("handled", 0).orderByDesc("alarm_time").last("limit 10")));
    }

    /** 处理报警 */
    @PostMapping("/{id}/handle")
    public Result<DeviceAlarm> handle(@PathVariable Long id, @RequestBody(required = false) HandleRequest request) {
        DeviceAlarm alarm = alarmMapper.selectById(id);
        if (alarm == null) {
            throw new BizException("报警记录不存在");
        }
        if (alarm.getHandled() != null && alarm.getHandled() == 1) {
            throw new BizException("该报警已处理");
        }
        alarm.setHandled(1);
        alarm.setHandleTime(LocalDateTime.now());
        alarm.setHandler(AuthContext.name());
        if (request != null && request.getRemark() != null) {
            alarm.setRemark(request.getRemark());
        }
        alarmMapper.updateById(alarm);
        return Result.ok("报警已处理", alarm);
    }

    public static class HandleRequest {
        private String remark;

        public String getRemark() {
            return remark;
        }

        public void setRemark(String remark) {
            this.remark = remark;
        }
    }
}
