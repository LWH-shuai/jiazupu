package com.family.heritage.service;

import com.family.heritage.dto.FamilyHistoryEditDTO;
import com.family.heritage.vo.FamilyHistoryVO;

/**
 * 家族历史服务：每家族一份主文档，全员可编辑，修改经家族管理员审核后生效（版本 +1）
 */
public interface FamilyHistoryService {

    /**
     * 当前生效版本（文档不存在时惰性初始化空文档）
     */
    FamilyHistoryVO get(Long familyId);

    /**
     * 家族管理员直接编辑（立即生效，版本 +1）
     */
    FamilyHistoryVO updateDirect(Long familyId, FamilyHistoryEditDTO dto, Long userId);

    /**
     * 成员提交编辑提案（审核通过后生效）
     */
    void submitEdit(Long familyId, FamilyHistoryEditDTO dto, Long userId);
}
