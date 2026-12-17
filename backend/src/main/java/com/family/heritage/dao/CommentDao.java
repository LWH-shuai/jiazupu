package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.CommentDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 内容评论表 DAO
 */
@Mapper
public interface CommentDao extends BaseMapper<CommentDO> {
}
