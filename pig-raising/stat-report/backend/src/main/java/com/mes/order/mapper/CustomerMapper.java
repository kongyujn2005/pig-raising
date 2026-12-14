package com.mes.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.order.entity.Customer;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CustomerMapper extends BaseMapper<Customer> {
}
