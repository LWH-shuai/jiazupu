package com.family.heritage.service;

import com.family.heritage.common.PageResult;
import com.family.heritage.dto.TimelineEventSaveDTO;
import com.family.heritage.vo.TimelineEventVO;

import java.util.List;

/**
 * 家族时间轴服务：投稿 / 审核 / 年代筛选 / 修改（管理员直改，成员走提案）
 */
public interface TimelineService {

    /**
     * 已发布事件列表（分支筛选 + 年份筛选）
     *
     * @param year 年份（如 2026，精确匹配，可选）
     */
    PageResult<TimelineEventVO> list(Long familyId, Long householdId, Integer year, long pageNo, long pageSize);

    /**
     * 年份锚点导航：已通过事件的 sort_year 去重列表（降序）
     */
    List<Integer> listYears(Long familyId);

    /**
     * 待审核列表（家族管理员）
     */
    PageResult<TimelineEventVO> listPending(Long familyId, String status, long pageNo, long pageSize);

    /**
     * 我的投稿记录（个人中心，含全部状态）
     */
    PageResult<TimelineEventVO> listMine(Long userId, long pageNo, long pageSize);

    TimelineEventVO submit(Long familyId, TimelineEventSaveDTO dto, Long userId);

    void review(Long familyId, Long eventId, String action, String comment, Long reviewerId);

    /**
     * 家族管理员直接修改；其他成员生成编辑提案（返回 null）
     */
    TimelineEventVO update(Long familyId, Long eventId, TimelineEventSaveDTO dto, Long userId);

    /**
     * 家族管理员直接删除；其他成员生成删除提案
     */
    void delete(Long familyId, Long eventId, Long userId);
}
