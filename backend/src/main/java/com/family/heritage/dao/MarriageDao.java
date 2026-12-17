package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.MarriageDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 配偶关系表 DAO
 */
@Mapper
public interface MarriageDao extends BaseMapper<MarriageDO> {
}
