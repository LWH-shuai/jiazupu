package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.FamilyHistoryDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 家族历史主文档表 DAO
 */
@Mapper
public interface FamilyHistoryDao extends BaseMapper<FamilyHistoryDO> {
}
