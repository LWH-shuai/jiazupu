package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.MuseumMediaDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 博物馆藏品文件表 DAO
 */
@Mapper
public interface MuseumMediaDao extends BaseMapper<MuseumMediaDO> {
}
