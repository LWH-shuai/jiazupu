package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.MessageDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 家族留言墙表 DAO
 */
@Mapper
public interface MessageDao extends BaseMapper<MessageDO> {
}
