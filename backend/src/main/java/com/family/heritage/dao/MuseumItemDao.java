package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.MuseumItemDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 博物馆藏品表 DAO
 */
@Mapper
public interface MuseumItemDao extends BaseMapper<MuseumItemDO> {
}
