package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 批量点赞状态出参（列表页徽标用）
 */
@Data
@Builder
public class LikeBatchVO {

    private Long targetId;

    private Boolean liked;

    private Long count;
}
