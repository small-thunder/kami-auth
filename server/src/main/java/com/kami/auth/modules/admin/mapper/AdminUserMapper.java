package com.kami.auth.modules.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.kami.auth.modules.admin.entity.AdminUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AdminUserMapper extends BaseMapper<AdminUser> {}
