package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.UserDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户表 DAO（MyBatis-Plus BaseMapper，复杂 SQL 后续在此扩展）
 */
@Mapper
public interface UserDao extends BaseMapper<UserDO> {
}
