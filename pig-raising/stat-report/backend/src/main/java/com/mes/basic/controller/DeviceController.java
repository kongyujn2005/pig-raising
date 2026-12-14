package com.mes.basic.controller;

import com.mes.basic.entity.Device;
import com.mes.basic.mapper.DeviceMapper;
import com.mes.common.CrudController;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/device")
public class DeviceController extends CrudController<Device> {

    public DeviceController(DeviceMapper mapper) {
        super(mapper);
    }

    @Override
    protected Set<String> likeFields() {
        return new HashSet<>(Arrays.asList("name", "code", "devType"));
    }

    @Override
    protected String defaultOrder() {
        return "id";
    }
}
