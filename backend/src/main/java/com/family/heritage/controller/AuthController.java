package com.family.heritage.controller;

import com.family.heritage.common.Result;
import com.family.heritage.dto.CancelAccountDTO;
import com.family.heritage.dto.ChangePasswordDTO;
import com.family.heritage.dto.LoginDTO;
import com.family.heritage.dto.PersonDTO;
import com.family.heritage.dto.RegisterDTO;
import com.family.heritage.entity.UserDO;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.service.AuthService;
import com.family.heritage.service.CaptchaService;
import com.family.heritage.vo.CaptchaVO;
import com.family.heritage.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "认证")
@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CaptchaService captchaService;

    @Operation(summary = "获取图形验证码（注册用，5 分钟有效）")
    @GetMapping("/captcha")
    public Result<CaptchaVO> captcha() {
        return Result.ok(captchaService.generate());
    }

    @Operation(summary = "注册（验证码 + 手机号 + 密码），成功后自动登录")
    @PostMapping("/register")
    public Result<LoginVO> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.ok(authService.register(dto));
    }

    @Operation(summary = "登录（手机号 + 密码）")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.ok(authService.login(dto));
    }

    @Operation(summary = "登出（token 加入黑名单）")
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            authService.logout(header.substring(7));
        }
        return Result.ok();
    }

    @Operation(summary = "当前登录用户信息")
    @GetMapping("/me")
    public Result<UserDO> getMe() {
        return Result.ok(authService.getCurrentUser(SecurityUtils.getUserId()));
    }
    @Operation(summary = "修改个人信息")
    @PostMapping("/update")
    public Result<Void> update(@Valid @RequestBody PersonDTO userDO) {
        // 越权防护：强制以当前登录用户身份修改，忽略请求体携带的 id
        userDO.setId(SecurityUtils.getUserId());
        authService.update(userDO);
        return Result.ok();
    }

    @Operation(summary = "修改密码（需登录）")
    @PostMapping("/change-password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto) {
        authService.changePassword(SecurityUtils.getUserId(), dto);
        return Result.ok();
    }

    @Operation(summary = "注销账号（密码确认；需先转让管理员或解散家族；注销后立即退出登录）")
    @PostMapping("/cancel-account")
    public Result<Void> cancelAccount(@Valid @RequestBody CancelAccountDTO dto, HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        String token = header != null && header.startsWith("Bearer ") ? header.substring(7) : null;
        authService.cancelAccount(SecurityUtils.getUserId(), dto.getPassword(), token);
        return Result.ok();
    }

    @Operation(summary = "上传头像")
    @PostMapping("/uploadAvatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        // 身份校验：未登录直接拒绝（匿名用户不可上传文件）
        SecurityUtils.getUserId();
        String url = authService.uploadAvatar(file);
        return Result.ok(url);
    }
}
