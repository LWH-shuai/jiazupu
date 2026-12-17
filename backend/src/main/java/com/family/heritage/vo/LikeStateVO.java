package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 点赞状态出参
 */
@Data
@Builder
public class LikeStateVO {

    /** 当前用户是否已点赞 */
    private Boolean liked;

    /** 点赞总数 */
    private Long count;
}
