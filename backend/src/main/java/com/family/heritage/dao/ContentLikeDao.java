package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.ContentLikeDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 内容点赞表 DAO
 */
@Mapper
public interface ContentLikeDao extends BaseMapper<ContentLikeDO> {
}
