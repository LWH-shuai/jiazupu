package com.family.heritage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.ResultCode;
import com.family.heritage.common.SensitiveWordChecker;
import com.family.heritage.dao.FamilyDao;
import com.family.heritage.dao.FamilyHistoryDao;
import com.family.heritage.dao.UserDao;
import com.family.heritage.dto.FamilyHistoryEditDTO;
import com.family.heritage.entity.FamilyDO;
import com.family.heritage.entity.FamilyHistoryDO;
import com.family.heritage.entity.UserDO;
import com.family.heritage.service.FamilyHistoryService;
import com.family.heritage.service.NotificationService;
import com.family.heritage.service.ProposalService;
import com.family.heritage.vo.FamilyHistoryVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 家族历史服务实现：
 * - 文档不存在时惰性初始化（版本 1 空文档）
 * - 家族管理员直接编辑立即生效（版本 +1）
 * - 其他成员编辑提交提案，审核通过后生效（版本 +1）
 */
@Service
@RequiredArgsConstructor
public class FamilyHistoryServiceImpl implements FamilyHistoryService {

    private final FamilyHistoryDao familyHistoryDao;
    private final FamilyDao familyDao;
    private final UserDao userDao;
    private final ProposalService proposalService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @Override
    public FamilyHistoryVO get(Long familyId) {
        return buildVO(getOrInit(familyId));
    }

    @Override
    public FamilyHistoryVO updateDirect(Long familyId, FamilyHistoryEditDTO dto, Long userId) {
        // 敏感词兜底过滤（标题/内容）
        SensitiveWordChecker.check(dto.getTitle(), dto.getContent());
        FamilyHistoryDO history = getOrInit(familyId);
        history.setTitle(dto.getTitle());
        history.setContent(dto.getContent());
        history.setVersion(history.getVersion() + 1);
        history.setUpdatedBy(userId);
        familyHistoryDao.updateById(history);
        return buildVO(history);
    }

    @Override
    public void submitEdit(Long familyId, FamilyHistoryEditDTO dto, Long userId) {
        FamilyHistoryDO history = getOrInit(familyId);
        proposalService.submitUpdate(familyId, "family_history", history.getId(),
                objectMapper.convertValue(dto, Map.class), userId);
        notificationService.notifyFamilyAdmins(familyId, "SUBMIT_PENDING", "收到家族历史修改提案",
                "有成员编辑了家族历史，请前往审核中心处理。", "family_history", history.getId());
    }

    // ---------------- 私有辅助 ----------------

    private FamilyHistoryDO getOrInit(Long familyId) {
        FamilyHistoryDO history = familyHistoryDao.selectOne(new LambdaQueryWrapper<FamilyHistoryDO>()
                .eq(FamilyHistoryDO::getFamilyId, familyId));
        if (history != null) {
            return history;
        }
        // 惰性初始化（并发下唯一索引兜底，冲突后重查）
        FamilyDO family = familyDao.selectById(familyId);
        if (family == null) {
            throw new BizException(ResultCode.FAMILY_NOT_FOUND);
        }
        FamilyHistoryDO initial = new FamilyHistoryDO();
        initial.setFamilyId(familyId);
        initial.setTitle(family.getName() + "家族史");
        initial.setContent("");
        initial.setVersion(1);
        try {
            familyHistoryDao.insert(initial);
            return initial;
        } catch (DuplicateKeyException e) {
            return familyHistoryDao.selectOne(new LambdaQueryWrapper<FamilyHistoryDO>()
                    .eq(FamilyHistoryDO::getFamilyId, familyId));
        }
    }

    private FamilyHistoryVO buildVO(FamilyHistoryDO history) {
        String updatedByName = null;
        if (history.getUpdatedBy() != null) {
            UserDO user = userDao.selectById(history.getUpdatedBy());
            updatedByName = user != null ? user.getNickname() : null;
        }
        return FamilyHistoryVO.builder()
                .id(history.getId())
                .familyId(history.getFamilyId())
                .title(history.getTitle())
                .content(history.getContent())
                .version(history.getVersion())
                .updatedByName(updatedByName)
                .updatedAt(history.getUpdatedAt())
                .build();
    }
}
