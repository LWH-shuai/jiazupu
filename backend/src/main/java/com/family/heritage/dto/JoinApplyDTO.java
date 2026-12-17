package com.family.heritage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 入族申请入参（凭邀请码）
 */
@Data
public class JoinApplyDTO {

    @NotBlank(message = "邀请码不能为空")
    private String inviteCode;

    /** 想加入的分支（可选） */
    private Long householdId;

    /** 申请时绑定的谱系人物（可选） */
    private Long personId;

    /** 辈分（可选） */
    private Integer generation;

    @Size(max = 50, message = "真实姓名最长 50 个字符")
    private String realName;

    @Size(max = 500, message = "关系说明最长 500 个字符")
    private String reason;
}
