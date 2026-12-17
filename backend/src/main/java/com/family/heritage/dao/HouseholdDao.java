package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.HouseholdDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 家庭分支表 DAO
 */
@Mapper
public interface HouseholdDao extends BaseMapper<HouseholdDO> {
}
