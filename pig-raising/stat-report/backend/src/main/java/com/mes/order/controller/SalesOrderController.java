package com.mes.order.controller;

import com.mes.common.CrudController;
import com.mes.order.entity.SalesOrder;
import com.mes.order.mapper.SalesOrderMapper;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sales-order")
public class SalesOrderController extends CrudController<SalesOrder> {

    public SalesOrderController(SalesOrderMapper mapper) {
        super(mapper);
    }

    @Override
    protected Set<String> likeFields() {
        return new HashSet<>(Arrays.asList("orderNo"));
    }

    @Override
    protected String defaultOrder() {
        return "id";
    }
}
