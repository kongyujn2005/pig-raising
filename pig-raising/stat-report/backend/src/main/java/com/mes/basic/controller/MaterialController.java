package com.mes.basic.controller;

import com.mes.basic.entity.Material;
import com.mes.basic.mapper.MaterialMapper;
import com.mes.common.CrudController;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/material")
public class MaterialController extends CrudController<Material> {

    public MaterialController(MaterialMapper mapper) {
        super(mapper);
    }

    @Override
    protected Set<String> likeFields() {
        return new HashSet<>(Arrays.asList("name", "code", "spec"));
    }

    @Override
    protected String defaultOrder() {
        return "code";
    }
}
