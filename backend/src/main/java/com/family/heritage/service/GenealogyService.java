package com.family.heritage.service;

import com.family.heritage.dto.MarriageSaveDTO;
import com.family.heritage.dto.PersonSaveDTO;
import com.family.heritage.vo.GenealogyVO;
import com.family.heritage.vo.MarriageVO;
import com.family.heritage.vo.PersonVO;

import java.util.List;

/**
 * 族谱服务：人物 / 配偶关系 / 全树数据
 * 编辑权限：家庭管理员仅本分支人物；家族管理员全家族（切面 + Service 双重校验）
 */
public interface GenealogyService {

    GenealogyVO getTree(Long familyId, Long householdId);

    PersonVO addPerson(Long familyId, PersonSaveDTO dto, Long operatorId);

    PersonVO updatePerson(Long familyId, Long personId, PersonSaveDTO dto, Long operatorId);

    void deletePerson(Long familyId, Long personId);

    MarriageVO addMarriage(Long familyId, MarriageSaveDTO dto);

    MarriageVO updateMarriage(Long familyId, Long marriageId, MarriageSaveDTO dto);

    void deleteMarriage(Long familyId, Long marriageId);

    /**
     * 离婚：从族谱移除夫妻一方（逻辑删除人物、清子女血缘引用、删除婚姻、解绑账号）
     */
    void divorceMarriage(Long familyId, Long marriageId, Long removePersonId);

    /**
     * 人物合并：把 source 并入 target（重复建档治理）。
     * 迁移子女引用、婚姻关系、账号绑定；目标缺失的档案字段用被并者补齐；
     * 被并者逻辑删除（可从回收站恢复）。
     */
    void mergePerson(Long familyId, Long sourcePersonId, Long targetPersonId, Long operatorId);

    /**
     * 回收站：已逻辑删除人物列表（updated_at 倒序）
     */
    List<PersonVO> listRecycleBin(Long familyId);

    /**
     * 从回收站恢复人物；若其父母仍在回收站/已不存在，则清空对应引用避免悬空
     */
    void restorePerson(Long familyId, Long personId);
}
