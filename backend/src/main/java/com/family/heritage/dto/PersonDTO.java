package com.family.heritage.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PersonDTO {
    Long id;
    private String nickname;
    private String phone;
    private String avatarUrl;
    Integer gender;
}
