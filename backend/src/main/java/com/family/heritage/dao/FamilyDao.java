package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.FamilyDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 家族表 DAO
 */
@Mapper
public interface FamilyDao extends BaseMapper<FamilyDO> {
}
