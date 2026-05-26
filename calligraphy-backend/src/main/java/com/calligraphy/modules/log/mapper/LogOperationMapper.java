package com.calligraphy.modules.log.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.calligraphy.modules.log.entity.LogOperation;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LogOperationMapper extends BaseMapper<LogOperation> {
}
