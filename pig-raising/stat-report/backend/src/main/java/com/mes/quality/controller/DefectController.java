package com.mes.quality.controller;

import com.mes.common.CrudController;
import com.mes.quality.entity.Defect;
import com.mes.quality.mapper.DefectMapper;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/defect")
public class DefectController extends CrudController<Defect> {

    public DefectController(DefectMapper mapper) {
        super(mapper);
    }

    @Override
    protected Set<String> likeFields() {
        return new HashSet<>(Arrays.asList("defectType"));
    }

    @Override
    protected String defaultOrder() {
        return "id";
    }
}
