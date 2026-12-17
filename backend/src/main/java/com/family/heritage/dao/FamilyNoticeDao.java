package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.FamilyNoticeDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 家族公告表 DAO
 */
@Mapper
public interface FamilyNoticeDao extends BaseMapper<FamilyNoticeDO> {
}
