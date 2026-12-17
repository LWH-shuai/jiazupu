package com.family.heritage.service;

import com.family.heritage.dto.ChangePasswordDTO;
import com.family.heritage.dto.LoginDTO;
import com.family.heritage.dto.PersonDTO;
import com.family.heritage.dto.RegisterDTO;
import com.family.heritage.entity.UserDO;
import com.family.heritage.vo.LoginVO;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 认证服务：注册 / 登录 / 登出 / 当前用户
 */
public interface AuthService {

    LoginVO register(RegisterDTO dto);

    LoginVO login(LoginDTO dto);

    void logout(String token);

    UserDO getCurrentUser(Long userId);


    void update(PersonDTO userDO);

    /** 修改密码（校验旧密码，BCrypt） */
    void changePassword(Long userId, ChangePasswordDTO dto);

    /**
     * 注销账号（密码确认）：解绑全部家族关系并匿名化用户资料，释放手机号；
     * 现任家族管理员需先转让管理员或解散家族。注销后当前 token 立即失效。
     */
    void cancelAccount(Long userId, String password, String token);

    String uploadAvatar(MultipartFile file);
}
