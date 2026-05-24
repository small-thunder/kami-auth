package com.kami.auth.modules.log.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.kami.auth.modules.log.entity.HeartbeatLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface HeartbeatLogMapper extends BaseMapper<HeartbeatLog> {}
