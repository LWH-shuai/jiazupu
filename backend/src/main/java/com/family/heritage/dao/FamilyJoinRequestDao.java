package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.FamilyJoinRequestDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 入族申请表 DAO
 */
@Mapper
public interface FamilyJoinRequestDao extends BaseMapper<FamilyJoinRequestDO> {
}
