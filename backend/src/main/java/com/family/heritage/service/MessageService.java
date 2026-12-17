package com.family.heritage.service;

import com.family.heritage.common.PageResult;
import com.family.heritage.dto.MessageSaveDTO;
import com.family.heritage.vo.MessageVO;

/**
 * 家族留言墙服务：全员可留言（留言寄语、缅怀先辈），管理员可删除
 */
public interface MessageService {

    PageResult<MessageVO> list(Long familyId, Long currentUserId, long pageNo, long pageSize);

    MessageVO add(Long familyId, MessageSaveDTO dto, Long userId);

    /**
     * 删除留言（家族管理员；留言人本人不可删，由管理员把关）
     */
    void delete(Long familyId, Long messageId);
}
