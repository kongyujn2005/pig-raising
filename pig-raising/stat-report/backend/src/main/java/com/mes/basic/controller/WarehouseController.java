package com.mes.basic.controller;

import com.mes.basic.entity.Warehouse;
import com.mes.basic.mapper.WarehouseMapper;
import com.mes.common.CrudController;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/warehouse")
public class WarehouseController extends CrudController<Warehouse> {

    public WarehouseController(WarehouseMapper mapper) {
        super(mapper);
    }

    @Override
    protected Set<String> likeFields() {
        return new HashSet<>(Arrays.asList("name", "code"));
    }

    @Override
    protected String defaultOrder() {
        return "code";
    }
}
