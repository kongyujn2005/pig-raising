package com.mes.basic.controller;

import com.mes.basic.entity.Route;
import com.mes.basic.mapper.RouteMapper;
import com.mes.common.CrudController;
import java.util.Collections;
import java.util.Set;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/route")
public class RouteController extends CrudController<Route> {

    public RouteController(RouteMapper mapper) {
        super(mapper);
    }

    @Override
    protected Set<String> likeFields() {
        return Collections.emptySet();
    }

    @Override
    protected String defaultOrder() {
        return "seq_no";
    }
}
