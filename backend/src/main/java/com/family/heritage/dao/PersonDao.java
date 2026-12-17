package com.family.heritage.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.heritage.entity.PersonDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 族谱人物表 DAO
 * 注意：实体带 @TableLogic，BaseMapper 的查询自动过滤 deleted=1；
 * 回收站需要查询已删除行，故此处用原生 SQL 显式查询。
 */
@Mapper
public interface PersonDao extends BaseMapper<PersonDO> {

    @Select("SELECT * FROM person WHERE family_id = #{familyId} AND deleted = 1 ORDER BY updated_at DESC")
    List<PersonDO> selectDeletedByFamily(@Param("familyId") Long familyId);

    @Select("SELECT * FROM person WHERE id = #{id} AND deleted = 1")
    PersonDO selectDeletedById(@Param("id") Long id);

    @Update("UPDATE person SET deleted = 0, updated_at = NOW() WHERE id = #{id} AND family_id = #{familyId} AND deleted = 1")
    int restoreById(@Param("id") Long id, @Param("familyId") Long familyId);
}
