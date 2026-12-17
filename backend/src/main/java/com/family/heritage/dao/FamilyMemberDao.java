package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.FamilyMemberDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 家族成员表 DAO
 */
@Mapper
public interface FamilyMemberDao extends BaseMapper<FamilyMemberDO> {
}
