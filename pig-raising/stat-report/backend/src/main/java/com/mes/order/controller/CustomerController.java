package com.mes.order.controller;

import com.mes.common.CrudController;
import com.mes.order.entity.Customer;
import com.mes.order.mapper.CustomerMapper;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/customer")
public class CustomerController extends CrudController<Customer> {

    public CustomerController(CustomerMapper mapper) {
        super(mapper);
    }

    @Override
    protected Set<String> likeFields() {
        return new HashSet<>(Arrays.asList("name", "code", "contact"));
    }

    @Override
    protected String defaultOrder() {
        return "id";
    }
}
