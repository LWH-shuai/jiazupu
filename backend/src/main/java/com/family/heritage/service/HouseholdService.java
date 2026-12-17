package com.family.heritage.service;

import com.family.heritage.dto.AppointAdminDTO;
import com.family.heritage.dto.CreateHouseholdDTO;
import com.family.heritage.dto.UpdateHouseholdDTO;
import com.family.heritage.vo.HouseholdVO;

import java.util.List;

/**
 * 分户服务：家庭分支 CRUD + 任免家庭管理员（家族管理员专属）
 */
public interface HouseholdService {

    List<HouseholdVO> list(Long familyId);

    HouseholdVO create(Long familyId, CreateHouseholdDTO dto);

    void update(Long householdId, UpdateHouseholdDTO dto);

    void delete(Long householdId);

    void appointAdmin(Long familyId, AppointAdminDTO dto);
}
