package com.mes.stock.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.stock.entity.StockTxn;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StockTxnMapper extends BaseMapper<StockTxn> {
}
