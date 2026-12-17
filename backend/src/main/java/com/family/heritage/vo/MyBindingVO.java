package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 我绑定的谱系人物（个人信息页展示）
 */
@Data
@Builder
public class MyBindingVO {

    private Long personId;

    private String personName;

    private Integer generation;

    private Integer gender;
}
