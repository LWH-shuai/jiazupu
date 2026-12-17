package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.NotificationDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 站内通知表 DAO
 */
@Mapper
public interface NotificationDao extends BaseMapper<NotificationDO> {
}
