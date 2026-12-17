package com.family.heritage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.ResultCode;
import com.family.heritage.common.RoleType;
import com.family.heritage.dao.FamilyMemberDao;
import com.family.heritage.dao.MarriageDao;
import com.family.heritage.dao.PersonDao;
import com.family.heritage.dao.UserDao;
import com.family.heritage.dto.MarriageSaveDTO;
import com.family.heritage.dto.PersonSaveDTO;
import com.family.heritage.entity.FamilyMemberDO;
import com.family.heritage.entity.MarriageDO;
import com.family.heritage.entity.PersonDO;
import com.family.heritage.entity.UserDO;
import com.family.heritage.security.CurrentFamilyContext;
import com.family.heritage.service.GenealogyService;
import com.family.heritage.service.StorageService;
import com.family.heritage.vo.GenealogyVO;
import com.family.heritage.vo.MarriageVO;
import com.family.heritage.vo.PersonVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.time.LocalDateTime;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 族谱服务实现
 * 数据策略：全家族 person + marriage 一次拉取（几千人量级），应用层组装；
 * 编辑权限在切面校验基础上，家庭管理员仅可操作本分支人物（双重校验）。
 */
@Service
@RequiredArgsConstructor
public class GenealogyServiceImpl implements GenealogyService {

    private final PersonDao personDao;
    private final MarriageDao marriageDao;
    private final FamilyMemberDao familyMemberDao;
    private final UserDao userDao;
    private final StorageService storageService;

    @Override
    public GenealogyVO getTree(Long familyId, Long householdId) {
        List<PersonDO> persons = personDao.selectList(new LambdaQueryWrapper<PersonDO>()
                .eq(PersonDO::getFamilyId, familyId)
                .eq(householdId != null, PersonDO::getHouseholdId, householdId)
                .orderByAsc(PersonDO::getGeneration)
                .orderByAsc(PersonDO::getId));
        List<MarriageDO> marriages = marriageDao.selectList(new LambdaQueryWrapper<MarriageDO>()
                .eq(MarriageDO::getFamilyId, familyId));

        Set<Long> personIds = persons.stream().map(PersonDO::getId).collect(Collectors.toSet());
        if (householdId != null) {
            // 分户视图：仅保留本分支人物参与的婚姻（跨分支婚姻展示在本分支时保留双方连线）
            marriages = marriages.stream()
                    .filter(m -> personIds.contains(m.getHusbandId()) || personIds.contains(m.getWifeId()))
                    .toList();
        }

        // 绑定账号信息 → 树节点头像
        List<FamilyMemberDO> bindings = familyMemberDao.selectList(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getFamilyId, familyId)
                .eq(FamilyMemberDO::getStatus, 1)
                .isNotNull(FamilyMemberDO::getPersonId)
                .in(CollectionUtils.isNotEmpty(personIds), FamilyMemberDO::getPersonId, personIds));
        Map<Long, FamilyMemberDO> bindingByPerson = bindings.stream()
                .collect(Collectors.toMap(FamilyMemberDO::getPersonId, Function.identity(), (a, b) -> a));
        List<Long> boundUserIds = bindings.stream().map(FamilyMemberDO::getUserId).distinct().toList();
        Map<Long, UserDO> userMap = boundUserIds.isEmpty() ? Collections.emptyMap()
                : userDao.selectBatchIds(boundUserIds).stream()
                        .collect(Collectors.toMap(UserDO::getId, Function.identity()));

        List<PersonVO> personVOs = persons.stream()
                .map(p -> buildPersonVO(p, bindingByPerson.get(p.getId()), userMap))
                .toList();
        List<MarriageVO> marriageVOs = marriages.stream().map(this::buildMarriageVO).toList();
        return GenealogyVO.builder().persons(personVOs).marriages(marriageVOs).build();
    }

    @Override
    public PersonVO addPerson(Long familyId, PersonSaveDTO dto, Long operatorId) {
        // 人像 key 归属校验：防止引用其他家族的存储文件
        checkKeyOwned(dto.getPhotoUrl(), familyId);
        CurrentFamilyContext.FamilyContext ctx = CurrentFamilyContext.get();
        Long targetHouseholdId = dto.getHouseholdId();
        if (ctx != null && ctx.role() == RoleType.HOUSEHOLD_ADMIN) {
            // 家庭管理员创建的人物强制归属自己分支
            targetHouseholdId = ctx.householdId();
        }
        validateParents(familyId, dto.getFatherId(), dto.getMotherId());

        PersonDO person = new PersonDO();
        person.setFamilyId(familyId);
        person.setHouseholdId(targetHouseholdId);
        applyPersonFields(person, dto);
        person.setCreatedBy(operatorId);
        person.setUpdatedBy(operatorId);
        // 未填辈分时按父亲辈分 +1 自动推断
        if (person.getGeneration() == null && person.getFatherId() != null) {
            PersonDO father = personDao.selectById(person.getFatherId());
            if (father != null && father.getGeneration() != null) {
                person.setGeneration(father.getGeneration() + 1);
            }
        }
        personDao.insert(person);
        return buildPersonVO(person, null, Collections.emptyMap());
    }

    @Override
    public PersonVO updatePerson(Long familyId, Long personId, PersonSaveDTO dto, Long operatorId) {
        // 人像 key 归属校验：防止引用其他家族的存储文件
        checkKeyOwned(dto.getPhotoUrl(), familyId);
        PersonDO person = getPerson(familyId, personId);
        checkHouseholdScope(person);
        if (isMemberSelfEdit(familyId, personId)) {
            // 成员自改：白名单字段落库，结构字段（父母/辈分/分支）即使 DTO 夹带也不覆盖
            applySelfEditFields(person, dto);
        } else {
            validateParents(familyId, dto.getFatherId(), dto.getMotherId());
            if (personId.equals(dto.getFatherId()) || personId.equals(dto.getMotherId())) {
                throw new BizException(ResultCode.PERSON_INVALID_RELATION, "父母不能是本人");
            }
            // 无环检测：待设父母不能是本人的后代（否则族谱图成环，布局死循环）
            validateNoCycle(personId, dto.getFatherId(), dto.getMotherId());
            applyPersonFields(person, dto);
        }
        person.setUpdatedBy(operatorId);
        personDao.updateById(person);
        return buildPersonVO(person, null, Collections.emptyMap());
    }

    /**
     * 人像 key 归属校验：非空时必须位于本家族目录（Family/{familyId}/...），防止跨家族引用他人文件。
     * http/https 开头的完整 URL 为历史遗留数据，直接放行（与 resolvePhotoAccessUrl 兼容口径一致）。
     */
    private void checkKeyOwned(String key, Long familyId) {
        if (!StringUtils.hasText(key) || key.startsWith("http://") || key.startsWith("https://")) {
            return;
        }
        if (!key.startsWith(StorageService.FAMILY_ROOT_DIR + "/" + familyId + "/")) {
            throw new BizException(ResultCode.PARAM_ERROR, "文件不属于本家族");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePerson(Long familyId, Long personId) {
        PersonDO person = getPerson(familyId, personId);
        checkHouseholdScope(person);
        // 有后代的人物禁止删除（保护血缘链）
        Long childrenCount = personDao.selectCount(new LambdaQueryWrapper<PersonDO>()
                .eq(PersonDO::getFatherId, personId)
                .or()
                .eq(PersonDO::getMotherId, personId));
        if (childrenCount > 0) {
            throw new BizException(ResultCode.PERSON_HAS_CHILDREN);
        }
        // 清理关联婚姻（物理删除）
        marriageDao.delete(new LambdaQueryWrapper<MarriageDO>()
                .eq(MarriageDO::getHusbandId, personId)
                .or()
                .eq(MarriageDO::getWifeId, personId));
        // 解绑成员关系
        familyMemberDao.update(null, Wrappers.lambdaUpdate(FamilyMemberDO.class)
                .eq(FamilyMemberDO::getPersonId, personId)
                .set(FamilyMemberDO::getPersonId, null));
        personDao.deleteById(personId);
    }

    @Override
    public MarriageVO addMarriage(Long familyId, MarriageSaveDTO dto) {
        validateMarriage(familyId, dto, null);
        // 家庭管理员仅可为涉及本分支人物的双方建立婚姻
        checkMarriageScopeOf(dto.getHusbandId(), dto.getWifeId());
        MarriageDO marriage = new MarriageDO();
        marriage.setFamilyId(familyId);
        applyMarriageFields(marriage, dto);
        marriageDao.insert(marriage);
        return buildMarriageVO(marriage);
    }

    @Override
    public MarriageVO updateMarriage(Long familyId, Long marriageId, MarriageSaveDTO dto) {
        MarriageDO marriage = getMarriage(familyId, marriageId);
        checkMarriageScope(marriage);
        validateMarriage(familyId, dto, marriageId);
        applyMarriageFields(marriage, dto);
        marriageDao.updateById(marriage);
        return buildMarriageVO(marriage);
    }

    @Override
    public void deleteMarriage(Long familyId, Long marriageId) {
        MarriageDO marriage = getMarriage(familyId, marriageId);
        checkMarriageScope(marriage);
        marriageDao.deleteById(marriageId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void divorceMarriage(Long familyId, Long marriageId, Long removePersonId) {
        MarriageDO marriage = getMarriage(familyId, marriageId);
        checkMarriageScope(marriage);
        Long husbandId = marriage.getHusbandId();
        Long wifeId = marriage.getWifeId();
        if (!Objects.equals(removePersonId, husbandId) && !Objects.equals(removePersonId, wifeId)) {
            throw new BizException(ResultCode.PARAM_ERROR, "removePersonId 必须是该婚姻的一方");
        }
        if (marriage.getDivorceDateDesc() != null && !marriage.getDivorceDateDesc().isEmpty()) {
            throw new BizException(ResultCode.MARRIAGE_NOT_ONGOING);
        }
        // ① 子女血缘：被移除者的 father_id / mother_id 引用置 null（留存方引用不动）
        personDao.update(null, Wrappers.lambdaUpdate(PersonDO.class)
                .eq(PersonDO::getFatherId, removePersonId)
                .set(PersonDO::getFatherId, null));
        personDao.update(null, Wrappers.lambdaUpdate(PersonDO.class)
                .eq(PersonDO::getMotherId, removePersonId)
                .set(PersonDO::getMotherId, null));
        // ② 删除被移除者的全部婚姻（含本条；防止其侧室/续弦残留婚姻悬空）
        marriageDao.delete(new LambdaQueryWrapper<MarriageDO>()
                .eq(MarriageDO::getHusbandId, removePersonId)
                .or()
                .eq(MarriageDO::getWifeId, removePersonId));
        // ③ 逻辑删除人物（@TableLogic → UPDATE person SET deleted=1）
        personDao.deleteById(removePersonId);
        // ④ 解绑账号：family_member.person_id 置 null，成员身份保留
        familyMemberDao.update(null, Wrappers.lambdaUpdate(FamilyMemberDO.class)
                .eq(FamilyMemberDO::getPersonId, removePersonId)
                .set(FamilyMemberDO::getPersonId, null));
    }

    // ---------------- 私有辅助 ----------------

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void mergePerson(Long familyId, Long sourcePersonId, Long targetPersonId, Long operatorId) {
        if (sourcePersonId.equals(targetPersonId)) {
            throw new BizException(ResultCode.PARAM_ERROR, "不能与自身合并");
        }
        PersonDO source = getPerson(familyId, sourcePersonId);
        PersonDO target = getPerson(familyId, targetPersonId);
        checkHouseholdScope(source);
        checkHouseholdScope(target);
        // 性别不一致视为非同一人，防止 father_id/mother_id 引用错乱
        if (source.getGender() != null && target.getGender() != null
                && source.getGender() != 0 && target.getGender() != 0
                && !source.getGender().equals(target.getGender())) {
            throw new BizException(ResultCode.PARAM_ERROR, "两人性别不一致，疑似非同一人，不能合并");
        }
        // ⓪ 无环检测：目标人物（含其祖先链）不能包含被并者的任何子女，
        //    否则子女引用改挂 target 后族谱成环（如 target 的父亲是被并者时会变成自环）
        List<PersonDO> sourceChildren = personDao.selectList(new LambdaQueryWrapper<PersonDO>()
                .eq(PersonDO::getFatherId, sourcePersonId)
                .or()
                .eq(PersonDO::getMotherId, sourcePersonId));
        if (!sourceChildren.isEmpty()) {
            Set<Long> targetAncestors = new HashSet<>();
            Deque<Long> stack = new ArrayDeque<>();
            stack.push(targetPersonId);
            while (!stack.isEmpty()) {
                Long current = stack.pop();
                if (!targetAncestors.add(current)) {
                    continue;
                }
                PersonDO p = personDao.selectById(current);
                if (p == null) {
                    continue;
                }
                if (p.getFatherId() != null) {
                    stack.push(p.getFatherId());
                }
                if (p.getMotherId() != null) {
                    stack.push(p.getMotherId());
                }
            }
            for (PersonDO child : sourceChildren) {
                if (targetAncestors.contains(child.getId())) {
                    throw new BizException(ResultCode.PARAM_ERROR,
                            "合并会导致族谱关系成环（目标人物是被并者的后代），请先调整两人的父子关系");
                }
            }
        }
        // ① 子女血缘引用迁移：father_id / mother_id → target
        personDao.update(null, Wrappers.lambdaUpdate(PersonDO.class)
                .eq(PersonDO::getFatherId, sourcePersonId)
                .set(PersonDO::getFatherId, targetPersonId));
        personDao.update(null, Wrappers.lambdaUpdate(PersonDO.class)
                .eq(PersonDO::getMotherId, sourcePersonId)
                .set(PersonDO::getMotherId, targetPersonId));
        // ② 婚姻迁移：配偶引用改挂 target；target 与该配偶已有婚姻则删被并者这条（防重）
        List<MarriageDO> marriages = marriageDao.selectList(new LambdaQueryWrapper<MarriageDO>()
                .eq(MarriageDO::getHusbandId, sourcePersonId)
                .or()
                .eq(MarriageDO::getWifeId, sourcePersonId));
        for (MarriageDO marriage : marriages) {
            Long spouseId = marriage.getHusbandId().equals(sourcePersonId)
                    ? marriage.getWifeId() : marriage.getHusbandId();
            if (spouseId.equals(targetPersonId)) {
                marriageDao.deleteById(marriage.getId());
                continue;
            }
            Long duplicate = marriageDao.selectCount(new LambdaQueryWrapper<MarriageDO>()
                    .eq(MarriageDO::getFamilyId, familyId)
                    .ne(MarriageDO::getId, marriage.getId())
                    .and(w -> w
                            .and(a -> a.eq(MarriageDO::getHusbandId, targetPersonId)
                                    .eq(MarriageDO::getWifeId, spouseId))
                            .or(b -> b.eq(MarriageDO::getHusbandId, spouseId)
                                    .eq(MarriageDO::getWifeId, targetPersonId))));
            if (duplicate > 0) {
                marriageDao.deleteById(marriage.getId());
            } else {
                if (marriage.getHusbandId().equals(sourcePersonId)) {
                    marriage.setHusbandId(targetPersonId);
                } else {
                    marriage.setWifeId(targetPersonId);
                }
                marriageDao.updateById(marriage);
            }
        }
        // ③ 档案补齐：目标缺失字段用被并者补充
        if (target.getBirthDate() == null) {
            target.setBirthDate(source.getBirthDate());
        }
        if (target.getDeathDate() == null) {
            target.setDeathDate(source.getDeathDate());
        }
        if (target.getSortYear() == null) {
            target.setSortYear(source.getSortYear());
        }
        if (!StringUtils.hasText(target.getAlias())) {
            target.setAlias(source.getAlias());
        }
        if (!StringUtils.hasText(target.getOriginPlace())) {
            target.setOriginPlace(source.getOriginPlace());
        }
        if (!StringUtils.hasText(target.getBiography())) {
            target.setBiography(source.getBiography());
        }
        if (!StringUtils.hasText(target.getPhotoUrl())) {
            target.setPhotoUrl(source.getPhotoUrl());
        }
        target.setUpdatedBy(operatorId);
        personDao.updateById(target);
        // ④ 账号绑定迁移：目标已被其他账号绑定则解绑被并者的绑定账号，否则迁移
        FamilyMemberDO sourceBinding = familyMemberDao.selectOne(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getPersonId, sourcePersonId)
                .eq(FamilyMemberDO::getStatus, 1));
        if (sourceBinding != null) {
            Long targetBound = familyMemberDao.selectCount(new LambdaQueryWrapper<FamilyMemberDO>()
                    .eq(FamilyMemberDO::getPersonId, targetPersonId)
                    .eq(FamilyMemberDO::getStatus, 1));
            if (targetBound > 0) {
                familyMemberDao.update(null, Wrappers.lambdaUpdate(FamilyMemberDO.class)
                        .eq(FamilyMemberDO::getId, sourceBinding.getId())
                        .set(FamilyMemberDO::getPersonId, null)
                        .set(FamilyMemberDO::getGeneration, null));
            } else {
                sourceBinding.setPersonId(targetPersonId);
                familyMemberDao.updateById(sourceBinding);
            }
        }
        // ⑤ 被并者逻辑删除（回收站可恢复）
        personDao.deleteById(sourcePersonId);
    }

    @Override
    public List<PersonVO> listRecycleBin(Long familyId) {
        return personDao.selectDeletedByFamily(familyId).stream()
                .map(p -> buildPersonVO(p, null, Collections.emptyMap()))
                .toList();
    }

    @Override
    public void restorePerson(Long familyId, Long personId) {
        PersonDO deleted = personDao.selectDeletedById(personId);
        if (deleted == null || !familyId.equals(deleted.getFamilyId())) {
            throw new BizException(ResultCode.PERSON_NOT_FOUND, "回收站中不存在该人物");
        }
        checkHouseholdScope(deleted);
        personDao.restoreById(personId, familyId);
        // 清理悬空父母引用：父母仍在回收站/已不存在时置空，避免树上渲染断链
        PersonDO restored = personDao.selectById(personId);
        boolean dirty = false;
        if (restored.getFatherId() != null && personDao.selectById(restored.getFatherId()) == null) {
            restored.setFatherId(null);
            dirty = true;
        }
        if (restored.getMotherId() != null && personDao.selectById(restored.getMotherId()) == null) {
            restored.setMotherId(null);
            dirty = true;
        }
        if (dirty) {
            personDao.updateById(restored);
        }
    }

    private PersonDO getPerson(Long familyId, Long personId) {
        PersonDO person = personDao.selectById(personId);
        if (person == null || !familyId.equals(person.getFamilyId())) {
            throw new BizException(ResultCode.PERSON_NOT_FOUND);
        }
        return person;
    }

    private MarriageDO getMarriage(Long familyId, Long marriageId) {
        MarriageDO marriage = marriageDao.selectById(marriageId);
        if (marriage == null || !familyId.equals(marriage.getFamilyId())) {
            throw new BizException(ResultCode.MARRIAGE_NOT_FOUND);
        }
        return marriage;
    }

    /**
     * 家庭管理员数据范围校验：仅可操作本分支人物
     */
    private void checkHouseholdScope(PersonDO person) {
        CurrentFamilyContext.FamilyContext ctx = CurrentFamilyContext.get();
        if (ctx != null && ctx.role() == RoleType.HOUSEHOLD_ADMIN
                && !ctx.householdId().equals(person.getHouseholdId())) {
            throw new BizException(ResultCode.PERSON_NOT_IN_HOUSEHOLD);
        }
    }

    /**
     * 家庭管理员婚姻范围校验：婚姻双方至少一方属于本分支
     */
    private void checkMarriageScope(MarriageDO marriage) {
        checkMarriageScopeOf(marriage.getHusbandId(), marriage.getWifeId());
    }

    private void checkMarriageScopeOf(Long husbandId, Long wifeId) {
        CurrentFamilyContext.FamilyContext ctx = CurrentFamilyContext.get();
        if (ctx == null || ctx.role() != RoleType.HOUSEHOLD_ADMIN) {
            return;
        }
        Set<Long> personIds = new HashSet<>();
        personIds.add(husbandId);
        personIds.add(wifeId);
        List<PersonDO> persons = personDao.selectBatchIds(personIds);
        boolean inScope = persons.stream()
                .anyMatch(p -> ctx.householdId().equals(p.getHouseholdId()));
        if (!inScope) {
            throw new BizException(ResultCode.PERSON_NOT_IN_HOUSEHOLD);
        }
    }

    private void validateParents(Long familyId, Long fatherId, Long motherId) {
        if (fatherId != null) {
            getPerson(familyId, fatherId);
        }
        if (motherId != null) {
            getPerson(familyId, motherId);
        }
    }

    /**
     * 父子关系无环检测：待设父母不能是本人的后代。
     * 从待设父母沿 father_id/mother_id 向上遍历祖先链，若遇到本人，
     * 说明本人是该父母的祖先（即该父母是自己的后代），设置后会成环。
     */
    private void validateNoCycle(Long personId, Long fatherId, Long motherId) {
        Deque<Long> stack = new ArrayDeque<>();
        if (fatherId != null) {
            stack.push(fatherId);
        }
        if (motherId != null) {
            stack.push(motherId);
        }
        Set<Long> visited = new HashSet<>();
        while (!stack.isEmpty()) {
            Long current = stack.pop();
            if (current.equals(personId)) {
                throw new BizException(ResultCode.PERSON_INVALID_RELATION,
                        "不能把自己的后代设为父母（族谱会成环）");
            }
            if (!visited.add(current)) {
                continue;
            }
            PersonDO p = personDao.selectById(current);
            if (p == null) {
                continue;
            }
            if (p.getFatherId() != null) {
                stack.push(p.getFatherId());
            }
            if (p.getMotherId() != null) {
                stack.push(p.getMotherId());
            }
        }
    }

    private void validateMarriage(Long familyId, MarriageSaveDTO dto, Long excludeMarriageId) {
        PersonDO husband = getPerson(familyId, dto.getHusbandId());
        PersonDO wife = getPerson(familyId, dto.getWifeId());
        if (husband.getId().equals(wife.getId())) {
            throw new BizException(ResultCode.PERSON_INVALID_RELATION, "配偶不能是本人");
        }
        // 同对夫妻防重：husbandId+wifeId 视为无序对，(a,b) 与 (b,a) 均视为重复；update 排除自身
        Long duplicate = marriageDao.selectCount(new LambdaQueryWrapper<MarriageDO>()
                .eq(MarriageDO::getFamilyId, familyId)
                .and(w -> w
                        .and(a -> a.eq(MarriageDO::getHusbandId, dto.getHusbandId())
                                .eq(MarriageDO::getWifeId, dto.getWifeId()))
                        .or(b -> b.eq(MarriageDO::getHusbandId, dto.getWifeId())
                                .eq(MarriageDO::getWifeId, dto.getHusbandId())))
                .ne(excludeMarriageId != null, MarriageDO::getId, excludeMarriageId));
        if (duplicate > 0) {
            throw new BizException(ResultCode.MARRIAGE_EXISTS);
        }
    }

    /**
     * 成员自改：仅当当前用户是 MEMBER 且绑定 personId == 目标人物；
     * 管理员路径返回 false（走完整字段落库）
     */
    private boolean isMemberSelfEdit(Long familyId, Long personId) {
        CurrentFamilyContext.FamilyContext ctx = CurrentFamilyContext.get();
        if (ctx == null || ctx.role() == null || ctx.role().allow(RoleType.HOUSEHOLD_ADMIN)) {
            return false;
        }
        FamilyMemberDO member = familyMemberDao.selectOne(Wrappers.lambdaQuery(FamilyMemberDO.class)
                .eq(FamilyMemberDO::getUserId, ctx.userId())
                .eq(FamilyMemberDO::getFamilyId, familyId)
                .eq(FamilyMemberDO::getStatus, 1)
                .eq(FamilyMemberDO::getPersonId, personId));
        if (member == null) {
            throw new BizException(ResultCode.FORBIDDEN);
        }
        return true;
    }

    /**
     * 成员自改白名单：不含 householdId/fatherId/motherId/generation/generationName
     */
    private void applySelfEditFields(PersonDO person, PersonSaveDTO dto) {
        person.setName(dto.getName());
        person.setAlias(dto.getAlias());
        person.setGender(dto.getGender() == null ? 0 : dto.getGender());
        person.setBirthDate(dto.getBirthDate());
        person.setDeathDate(dto.getDeathDate());
        person.setSortYear(deriveSortYear(dto.getBirthDate(), dto.getDeathDate(), dto.getSortYear()));
        person.setIsLiving(dto.getIsLiving() == null ? 0 : dto.getIsLiving());
        person.setOriginPlace(dto.getOriginPlace());
        person.setBiography(dto.getBiography());
        person.setPhotoUrl(dto.getPhotoUrl());
    }

    private void applyPersonFields(PersonDO person, PersonSaveDTO dto) {
        person.setName(dto.getName());
        person.setAlias(dto.getAlias());
        person.setGender(dto.getGender() == null ? 0 : dto.getGender());
        person.setFatherId(dto.getFatherId());
        person.setMotherId(dto.getMotherId());
        person.setGeneration(dto.getGeneration());
        person.setGenerationName(dto.getGenerationName());
        person.setBirthDate(dto.getBirthDate());
        person.setDeathDate(dto.getDeathDate());
        person.setSortYear(deriveSortYear(dto.getBirthDate(), dto.getDeathDate(), dto.getSortYear()));
        person.setIsLiving(dto.getIsLiving() == null ? 0 : dto.getIsLiving());
        person.setOriginPlace(dto.getOriginPlace());
        person.setBiography(dto.getBiography());
        person.setPhotoUrl(dto.getPhotoUrl());
    }

    /**
     * sort_year 自动提取：出生年 → 去世年 → 手填值。
     * 日期字段（datetime）优先，避免手填缺漏错漏；无日期时保留手填。
     */
    private Integer deriveSortYear(LocalDateTime birthDate, LocalDateTime deathDate, Integer manual) {
        if (birthDate != null) {
            return birthDate.getYear();
        }
        if (deathDate != null) {
            return deathDate.getYear();
        }
        return manual;
    }

    private void applyMarriageFields(MarriageDO marriage, MarriageSaveDTO dto) {
        marriage.setHusbandId(dto.getHusbandId());
        marriage.setWifeId(dto.getWifeId());
        marriage.setMarriageType(dto.getMarriageType() == null ? 1 : dto.getMarriageType());
        marriage.setMarriageDateDesc(dto.getMarriageDateDesc());
        marriage.setDivorceDateDesc(dto.getDivorceDateDesc());
        marriage.setNote(dto.getNote());
    }

    private PersonVO buildPersonVO(PersonDO person, FamilyMemberDO binding, Map<Long, UserDO> userMap) {
        UserDO boundUser = binding == null ? null : userMap.get(binding.getUserId());
        return PersonVO.builder()
                .id(person.getId())
                .householdId(person.getHouseholdId())
                .name(person.getName())
                .alias(person.getAlias())
                .gender(person.getGender())
                .fatherId(person.getFatherId())
                .motherId(person.getMotherId())
                .generation(person.getGeneration())
                .generationName(person.getGenerationName())
                .birthDate(person.getBirthDate())
                .deathDate(person.getDeathDate())
                .sortYear(person.getSortYear())
                .isLiving(person.getIsLiving())
                .originPlace(person.getOriginPlace())
                .biography(person.getBiography())
                .photoUrl(resolvePhotoAccessUrl(person.getPhotoUrl()))
                .photoKey(person.getPhotoUrl())
                .avatarUrl(boundUser != null ? boundUser.getAvatarUrl() : null)
                .boundUserId(boundUser != null ? boundUser.getId() : null)
                .boundNickname(boundUser != null ? boundUser.getNickname() : null)
                .build();
    }

    /**
     * 照片访问地址：库中 photo_url 存 storageKey，输出时转签名访问 URL；
     * 兼容旧数据（http 开头的完整 URL 直接透传）
     */
    private String resolvePhotoAccessUrl(String photoUrl) {
        if (!StringUtils.hasText(photoUrl) || photoUrl.startsWith("http")) {
            return photoUrl;
        }
        return storageService.getAccessUrl(photoUrl);
    }

    private MarriageVO buildMarriageVO(MarriageDO marriage) {
        return MarriageVO.builder()
                .id(marriage.getId())
                .husbandId(marriage.getHusbandId())
                .wifeId(marriage.getWifeId())
                .marriageType(marriage.getMarriageType())
                .marriageDateDesc(marriage.getMarriageDateDesc())
                .divorceDateDesc(marriage.getDivorceDateDesc())
                .note(marriage.getNote())
                .build();
    }
}
