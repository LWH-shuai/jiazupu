package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.FamilyGenerationCharDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 家族辈分字配置 Dao
 */
@Mapper
public interface FamilyGenerationCharDao extends BaseMapper<FamilyGenerationCharDO> {
}
