package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.TimelineEventDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 时间轴事件表 DAO
 */
@Mapper
public interface TimelineEventDao extends BaseMapper<TimelineEventDO> {
}
