package com.family.heritage.service;

import com.family.heritage.common.PageResult;
import com.family.heritage.dto.MuseumItemSaveDTO;
import com.family.heritage.vo.MuseumItemVO;

/**
 * 家史博物馆服务：多文件投稿 / 审核 / 三维筛选（类型×年代×分支）/ 详情
 */
public interface MuseumService {

    /**
     * 已收录藏品列表（类型/分支/年代三维筛选）
     */
    PageResult<MuseumItemVO> list(Long familyId, String type, Long householdId, Integer year,
                                  long pageNo, long pageSize);

    /**
     * 待审核列表（家族管理员）
     */
    PageResult<MuseumItemVO> listPending(Long familyId, String status, long pageNo, long pageSize);

    /**
     * 我的投稿记录（个人中心，含全部状态）
     */
    PageResult<MuseumItemVO> listMine(Long userId, long pageNo, long pageSize);

    /**
     * 藏品详情（含媒体文件，浏览数 +1）
     */
    MuseumItemVO getDetail(Long familyId, Long itemId);

    MuseumItemVO submit(Long familyId, MuseumItemSaveDTO dto, Long userId);

    void review(Long familyId, Long itemId, String action, String comment, Long reviewerId);

    /**
     * 家族管理员直接修改；其他成员生成编辑提案（返回 null）
     */
    MuseumItemVO update(Long familyId, Long itemId, MuseumItemSaveDTO dto, Long userId);

    /**
     * 家族管理员直接删除（含媒体文件）；其他成员生成删除提案
     */
    void delete(Long familyId, Long itemId, Long userId);
}
