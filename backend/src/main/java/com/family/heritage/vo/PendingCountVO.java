package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 审核中心待审数量聚合出参（家族管理员端角标）
 */
@Data
@Builder
public class PendingCountVO {

    /** 待审核入族申请数 */
    private Integer joinRequests;

    /** 待审核时间轴事件数 */
    private Integer timelineEvents;

    /** 待审核博物馆藏品数 */
    private Integer museumItems;

    /** 待审核编辑提案数 */
    private Integer proposals;
}
