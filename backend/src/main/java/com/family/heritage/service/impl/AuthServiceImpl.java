package com.family.heritage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.family.heritage.common.ResultCode;
import com.family.heritage.dao.FamilyDao;
import com.family.heritage.dao.FamilyMemberDao;
import com.family.heritage.dao.UserDao;
import com.family.heritage.dto.ChangePasswordDTO;
import com.family.heritage.dto.LoginDTO;
import com.family.heritage.dto.PersonDTO;
import com.family.heritage.dto.RegisterDTO;
import com.family.heritage.entity.FamilyMemberDO;
import com.family.heritage.entity.UserDO;
import com.family.heritage.exception.BizException;
import com.family.heritage.security.JwtUtil;
import com.family.heritage.service.AuthService;
import com.family.heritage.service.CaptchaService;
import com.family.heritage.service.TokenBlacklist;
import com.family.heritage.utils.CosUtils;
import com.family.heritage.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 认证服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String PHONE_CLOSED_PREFIX = "-";
    private static final String CLOSED_CHARS = "0123456789";

    private final UserDao userDao;
    private final FamilyMemberDao familyMemberDao;
    private final FamilyDao familyDao;
    private final CaptchaService captchaService;
    private final JwtUtil jwtUtil;
    private final TokenBlacklist tokenBlacklist;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();
    @Autowired
    private CosUtils cosUtils;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO register(RegisterDTO dto) {
        // 1. 校验图形验证码（一次性，成败均失效）
        captchaService.verify(dto.getCaptchaId(), dto.getCaptchaCode());
        // 2. 手机号唯一
        Long exists = userDao.selectCount(new LambdaQueryWrapper<UserDO>().eq(UserDO::getPhone, dto.getPhone()));
        if (exists > 0) {
            throw new BizException(ResultCode.PHONE_EXISTS);
        }
        // 3. 创建用户
        UserDO user = new UserDO();
        user.setPhone(dto.getPhone());
        //TODO encode  BCrypt算法  最多只处理密码前 72 字节  密码多余72字节会舍弃
        // 登录校验必须用 matches ()
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname());
        user.setGender(0);
        user.setStatus(1);
        userDao.insert(user);
        return buildLoginVO(user);
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        UserDO user = userDao.selectOne(new LambdaQueryWrapper<UserDO>().eq(UserDO::getPhone, dto.getPhone()));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BizException(ResultCode.USER_NOT_FOUND);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(ResultCode.ACCOUNT_DISABLED);
        }
        user.setLastLoginAt(LocalDateTime.now());
        userDao.updateById(user);
        return buildLoginVO(user);
    }

    @Override
    public void changePassword(Long userId, ChangePasswordDTO dto) {
        UserDO user = userDao.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.USER_NOT_FOUND);
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BizException(ResultCode.PARAM_ERROR, "当前密码不正确");
        }
        if (passwordEncoder.matches(dto.getNewPassword(), user.getPassword())) {
            throw new BizException(ResultCode.PARAM_ERROR, "新密码不能与当前密码相同");
        }
        UserDO update = new UserDO();
        update.setId(userId);
        update.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userDao.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelAccount(Long userId, String password, String token) {
        UserDO user = userDao.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.USER_NOT_FOUND);
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BizException(ResultCode.PARAM_ERROR, "登录密码不正确");
        }
        // 1. 现任家族管理员必须先转让管理员或解散家族（避免家族管理僵死）
        Long adminCount = familyMemberDao.selectCount(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getUserId, userId)
                .eq(FamilyMemberDO::getStatus, 1)
                .eq(FamilyMemberDO::getRole, "family_admin"));
        if (adminCount > 0) {
            throw new BizException(ResultCode.PARAM_ERROR, "你仍是某个家族的管理员，请先转让管理员或解散该家族后再注销账号");
        }
        // 2. 解绑全部家族关系（活跃成员扣减家族成员数冗余）
        List<FamilyMemberDO> members = familyMemberDao.selectList(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getUserId, userId));
        for (FamilyMemberDO member : members) {
            if (member.getStatus() != null && member.getStatus() == 1) {
                familyDao.update(null, Wrappers.lambdaUpdate(com.family.heritage.entity.FamilyDO.class)
                        .eq(com.family.heritage.entity.FamilyDO::getId, member.getFamilyId())
                        .setSql("member_count = GREATEST(member_count - 1, 0)"));
            }
        }
        familyMemberDao.delete(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getUserId, userId));
        // 3. 匿名化用户（历史内容的作者占位保留），手机号释放：占位号恒以 '-' 开头，
        //    与真实手机号（1 开头）绝不冲突，满足 uk_phone 唯一约束
        String closedPhone = PHONE_CLOSED_PREFIX + randomDigits(10);
        userDao.update(null, Wrappers.lambdaUpdate(UserDO.class)
                .eq(UserDO::getId, userId)
                .set(UserDO::getPhone, closedPhone)
                .set(UserDO::getPassword, passwordEncoder.encode(UUID.randomUUID().toString()))
                .set(UserDO::getNickname, "已注销用户")
                .set(UserDO::getAvatarUrl, null)
                .set(UserDO::getGender, 0)
                .set(UserDO::getStatus, 0)
                .set(UserDO::getExt, null));
        // 4. 删除 COS 头像文件（隐私合规；失败仅告警）
        if (StringUtils.hasText(user.getAvatarUrl())) {
            try {
                cosUtils.deleteFile(user.getAvatarUrl());
            } catch (Exception e) {
                log.warn("注销账号删除头像失败: userId={}", userId, e);
            }
        }
        // 5. 当前 token 立即失效
        if (StringUtils.hasText(token)) {
            tokenBlacklist.add(token, jwtUtil.getExpireMillis() / 1000);
        }
        log.info("账号已注销: userId={}", userId);
    }

    /** 生成 n 位随机数字串（注销账号手机号占位用） */
    private String randomDigits(int n) {
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) {
            sb.append(CLOSED_CHARS.charAt(random.nextInt(CLOSED_CHARS.length())));
        }
        return sb.toString();
    }

    @Override
    public void logout(String token) {
        tokenBlacklist.add(token, jwtUtil.getExpireMillis() / 1000);
    }

    @Override
    public UserDO getCurrentUser(Long userId) {
        return userDao.selectById(userId);
    }

    private LoginVO buildLoginVO(UserDO user) {
        return LoginVO.builder()
                .token(jwtUtil.generate(user.getId()))
                .userId(user.getId())
                .nickname(user.getNickname())
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .build();
    }

    @Override
    public void update(PersonDTO userDO) {
        //1.检车是否存在这个用户
        UserDO user = userDao.selectById(userDO.getId());
        if (user == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "用户不存在");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(ResultCode.ACCOUNT_DISABLED);
        }
        // 手机号预检：修改手机号时先查重（uk_phone 唯一），避免直接落库报唯一键错误
        if (StringUtils.hasText(userDO.getPhone()) && !userDO.getPhone().equals(user.getPhone())) {
            Long exists = userDao.selectCount(new LambdaQueryWrapper<UserDO>()
                    .eq(UserDO::getPhone, userDO.getPhone()));
            if (exists > 0) {
                throw new BizException(ResultCode.PARAM_ERROR, "该手机号已被使用");
            }
        }

        UserDO userDO1 = new UserDO();
        userDO1.setId(userDO.getId());
        userDO1.setPhone(userDO.getPhone());
        userDO1.setNickname(userDO.getNickname());
        userDO1.setGender(userDO.getGender());
        //判断是否需要删除cos 里面的旧头像
        // 判断是否需要删除 COS 里的旧头像
        String oldurl = user.getAvatarUrl(); // 直接赋值，省去 if

        if (oldurl != null && !oldurl.equals(userDO.getAvatarUrl())) {
            cosUtils.deleteFile(oldurl);
        }
        userDO1.setAvatarUrl(userDO.getAvatarUrl());
        userDao.updateById(userDO1);

    }

    @Override
    public String uploadAvatar(MultipartFile file){
        // 后端兜底校验：仅允许图片扩展名，最大 5MB（防绕过前端限制直调接口）
        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dotIndex = originalName.lastIndexOf('.');
        String ext = dotIndex >= 0 ? originalName.substring(dotIndex + 1).toLowerCase(java.util.Locale.ROOT) : "";
        if (!Set.of("jpg", "jpeg", "png", "webp", "gif").contains(ext)) {
            throw new BizException(ResultCode.FILE_TYPE_NOT_ALLOWED, "头像仅支持 jpg/jpeg/png/webp/gif");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            throw new BizException(ResultCode.FILE_TOO_LARGE, "头像最大 5MB");
        }
        String url;
        try {
            url = cosUtils.uploadFile(file, "avatars");
        } catch (IOException e) {
            log.error("头像上传失败", e);
            throw new BizException(ResultCode.PARAM_ERROR, "头像上传失败，请重试");
        }
        return url;
    }
}
