package com.family.heritage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.ResultCode;
import com.family.heritage.common.RoleType;
import com.family.heritage.dao.FamilyMemberDao;
import com.family.heritage.dao.HouseholdDao;
import com.family.heritage.dao.PersonDao;
import com.family.heritage.dto.AppointAdminDTO;
import com.family.heritage.dto.CreateHouseholdDTO;
import com.family.heritage.dto.UpdateHouseholdDTO;
import com.family.heritage.entity.FamilyMemberDO;
import com.family.heritage.entity.HouseholdDO;
import com.family.heritage.entity.PersonDO;
import com.family.heritage.service.HouseholdService;
import com.family.heritage.vo.HouseholdVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 分户服务实现
 */
@Service
@RequiredArgsConstructor
public class HouseholdServiceImpl implements HouseholdService {

    private final HouseholdDao householdDao;
    private final FamilyMemberDao familyMemberDao;
    private final PersonDao personDao;

    @Override
    public List<HouseholdVO> list(Long familyId) {
        List<HouseholdDO> households = householdDao.selectList(new LambdaQueryWrapper<HouseholdDO>()
                .eq(HouseholdDO::getFamilyId, familyId)
                .orderByAsc(HouseholdDO::getSortOrder)
                .orderByAsc(HouseholdDO::getId));
        if (households.isEmpty()) {
            return Collections.emptyList();
        }
        // 各分支人物数（person 逻辑删除自动过滤）
        Map<Long, Long> personCountMap = personDao.selectMaps(new QueryWrapper<PersonDO>()
                        .select("household_id, COUNT(*) AS cnt")
                        .eq("family_id", familyId)
                        .groupBy("household_id"))
                .stream()
                .filter(m -> m.get("household_id") != null)
                .collect(Collectors.toMap(
                        m -> Long.valueOf(m.get("household_id").toString()),
                        m -> Long.valueOf(m.get("cnt").toString())));
        List<Long> ancestorIds = households.stream().map(HouseholdDO::getAncestorId)
                .filter(Objects::nonNull).toList();
        Map<Long, String> ancestorNameMap = ancestorIds.isEmpty() ? Collections.emptyMap()
                : personDao.selectBatchIds(ancestorIds).stream()
                        .collect(Collectors.toMap(PersonDO::getId, PersonDO::getName));

        return households.stream()
                .map(h -> HouseholdVO.builder()
                        .id(h.getId())
                        .familyId(h.getFamilyId())
                        .name(h.getName())
                        .ancestorId(h.getAncestorId())
                        .ancestorName(h.getAncestorId() == null ? null : ancestorNameMap.get(h.getAncestorId()))
                        .intro(h.getIntro())
                        .sortOrder(h.getSortOrder())
                        .memberCount(Long.valueOf(personCountMap.getOrDefault(h.getId(), 0L).intValue()))
                        .build())
                .toList();
    }

    @Override
    public HouseholdVO create(Long familyId, CreateHouseholdDTO dto) {
        HouseholdDO household = new HouseholdDO();
        household.setFamilyId(familyId);
        household.setName(dto.getName());
        household.setAncestorId(dto.getAncestorId());
        household.setIntro(dto.getIntro());
        household.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        householdDao.insert(household);
        return buildVO(household);
    }

    @Override
    public void update(Long householdId, UpdateHouseholdDTO dto) {
        HouseholdDO household = getHousehold(householdId);
        household.setName(dto.getName());
        household.setAncestorId(dto.getAncestorId());
        household.setIntro(dto.getIntro());
        if (dto.getSortOrder() != null) {
            household.setSortOrder(dto.getSortOrder());
        }
        householdDao.updateById(household);
    }

    @Override
    public void delete(Long householdId) {
        HouseholdDO household = getHousehold(householdId);
        Long personCount = personDao.selectCount(new LambdaQueryWrapper<PersonDO>()
                .eq(PersonDO::getHouseholdId, householdId));
        Long memberCount = familyMemberDao.selectCount(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getHouseholdId, householdId)
                .eq(FamilyMemberDO::getStatus, 1));
        if (personCount > 0 || memberCount > 0) {
            throw new BizException(ResultCode.HOUSEHOLD_HAS_MEMBERS);
        }
        householdDao.deleteById(householdId);
    }

    @Override
    public void appointAdmin(Long familyId, AppointAdminDTO dto) {
        FamilyMemberDO target = familyMemberDao.selectOne(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getUserId, dto.getUserId())
                .eq(FamilyMemberDO::getFamilyId, familyId)
                .eq(FamilyMemberDO::getStatus, 1));
        if (target == null) {
            throw new BizException(ResultCode.MEMBER_NOT_FOUND);
        }
        if (RoleType.FAMILY_ADMIN.getCode().equals(target.getRole())) {
            throw new BizException(ResultCode.FORBIDDEN, "不能调整家族管理员");
        }
        if (dto.getHouseholdId() != null) {
            // 任命家庭管理员
            HouseholdDO household = getHousehold(dto.getHouseholdId());
            if (!familyId.equals(household.getFamilyId())) {
                throw new BizException(ResultCode.HOUSEHOLD_NOT_FOUND);
            }
            target.setRole(RoleType.HOUSEHOLD_ADMIN.getCode());
            target.setHouseholdId(dto.getHouseholdId());
        } else {
            // 撤销家庭管理员（降为普通成员）
            target.setRole(RoleType.MEMBER.getCode());
            target.setHouseholdId(null);
        }
        familyMemberDao.updateById(target);
    }

    private HouseholdDO getHousehold(Long householdId) {
        HouseholdDO household = householdDao.selectById(householdId);
        if (household == null) {
            throw new BizException(ResultCode.HOUSEHOLD_NOT_FOUND);
        }
        return household;
    }

    private HouseholdVO buildVO(HouseholdDO household) {
        return HouseholdVO.builder()
                .id(household.getId())
                .familyId(household.getFamilyId())
                .name(household.getName())
                .ancestorId(household.getAncestorId())
                .intro(household.getIntro())
                .sortOrder(household.getSortOrder())
                .memberCount(0L)
                .build();
    }
}
