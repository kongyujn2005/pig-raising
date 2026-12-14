package com.livestock.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.livestock.entity.Livestock;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LivestockMapper extends BaseMapper<Livestock> {
}
