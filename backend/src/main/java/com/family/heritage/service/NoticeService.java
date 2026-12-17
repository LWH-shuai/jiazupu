package com.family.heritage.service;

import com.family.heritage.common.PageResult;
import com.family.heritage.dto.NoticeSaveDTO;
import com.family.heritage.vo.NoticeVO;

/**
 * 家族公告服务：全员可见，仅家族管理员可发布/编辑/删除
 */
public interface NoticeService {

    PageResult<NoticeVO> list(Long familyId, long pageNo, long pageSize);

    NoticeVO create(Long familyId, NoticeSaveDTO dto, Long userId);

    void update(Long familyId, Long noticeId, NoticeSaveDTO dto);

    void delete(Long familyId, Long noticeId);
}
