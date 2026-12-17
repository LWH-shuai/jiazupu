package com.family.heritage.service;

import com.family.heritage.common.PageResult;
import com.family.heritage.vo.ProposalVO;

import java.util.Map;

/**
 * 通用编辑提案服务（修改/删除已有内容需家族管理员审核）：
 * 目标类型：timeline_event / family_history / museum_item
 */
public interface ProposalService {

    void submitUpdate(Long familyId, String targetType, Long targetId, Map<String, Object> proposedData, Long userId);

    void submitDelete(Long familyId, String targetType, Long targetId, Long userId);

    PageResult<ProposalVO> list(Long familyId, String status, long pageNo, long pageSize);

    /**
     * 审核提案：APPROVE 时事务内将 proposedData 应用到目标表（family_history 则 version+1）
     */
    void review(Long familyId, Long proposalId, String action, String comment, Long reviewerId);
}
