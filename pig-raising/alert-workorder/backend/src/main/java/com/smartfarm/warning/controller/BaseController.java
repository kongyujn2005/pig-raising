package com.smartfarm.warning.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartfarm.warning.common.Result;
import com.smartfarm.warning.entity.Barn;
import com.smartfarm.warning.entity.SensorDevice;
import com.smartfarm.warning.entity.SysStaff;
import com.smartfarm.warning.mapper.BarnMapper;
import com.smartfarm.warning.mapper.SensorDeviceMapper;
import com.smartfarm.warning.mapper.SysStaffMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 基础数据：圈舍、人员、监测指标
 */
@RestController
@RequestMapping("/base")
@RequiredArgsConstructor
public class BaseController {

    private final BarnMapper barnMapper;
    private final SysStaffMapper staffMapper;
    private final SensorDeviceMapper deviceMapper;

    @GetMapping("/barns")
    public Result<List<Barn>> barns() {
        return Result.success(barnMapper.selectList(
                new LambdaQueryWrapper<Barn>().orderByAsc(Barn::getId)));
    }

    @GetMapping("/staff")
    public Result<List<SysStaff>> staff() {
        return Result.success(staffMapper.selectList(
                new LambdaQueryWrapper<SysStaff>()
                        .eq(SysStaff::getStatus, 1)
                        .orderByAsc(SysStaff::getId)));
    }

    @GetMapping("/devices")
    public Result<List<SensorDevice>> devices() {
        return Result.success(deviceMapper.selectList(
                new LambdaQueryWrapper<SensorDevice>()
                        .eq(SensorDevice::getStatus, 1)
                        .orderByAsc(SensorDevice::getId)));
    }
}
