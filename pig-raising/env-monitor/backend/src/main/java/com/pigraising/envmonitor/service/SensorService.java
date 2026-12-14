package com.pigraising.envmonitor.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pigraising.envmonitor.entity.Sensor;
import com.pigraising.envmonitor.mapper.SensorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 传感器台账查询
 */
@Service
@RequiredArgsConstructor
public class SensorService {

    private final SensorMapper sensorMapper;

    public List<Sensor> listSensors() {
        return sensorMapper.selectList(Wrappers.<Sensor>lambdaQuery().orderByAsc(Sensor::getId));
    }
}
