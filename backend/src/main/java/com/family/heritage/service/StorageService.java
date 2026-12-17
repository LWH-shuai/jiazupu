package com.family.heritage.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.UUID;

/**
 * 文件存储抽象：
 * - local 实现：本地目录（开发环境）
 * - cos 实现：腾讯云 COS 私有桶 + 签名 URL（生产环境；换阿里 OSS 时新增实现即可，业务代码不变）
 *
 * storageKey 目录结构：Family/{familyId}/{bizType}/{category}/{yyyyMM}/{uuid}{ext}
 * - Family 为总目录，其下按家族 id 隔离各家族数据
 * - bizType 按业务/页面隔离（museum、avatar ...）
 * - category 按文件类型细分（image/video/audio/pdf/other），如博物馆照片、视频分目录存放
 */
public interface StorageService {

    /** 家族数据总目录名 */
    String FAMILY_ROOT_DIR = "Family";

    DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyyMM");

    /**
     * 上传文件，返回 storageKey（对象键，含目录结构）
     *
     * @param file     文件
     * @param bizType  业务类型（museum / timeline ...）
     * @param familyId 所属家族（用于目录隔离）
     * @param category 文件类别（image/video/audio/pdf），由前端显式选择；传 null 时按扩展名推断
     */
    String upload(MultipartFile file, String bizType, Long familyId, String category);

    /**
     * 生成可访问 URL：local 返回相对路径（/api/v1/files/{key}），cos 返回短时效签名 URL
     */
    String getAccessUrl(String storageKey);

    /**
     * 本地实现返回文件资源（COS 实现返回 empty，由 getAccessUrl 302 跳转）
     */
    Optional<Resource> loadAsResource(String storageKey);

    /**
     * 打开对象内容输入流（调用方负责关闭）。用于同源代理流式输出（如导出长图时取头像），
     * 避免浏览器直连对象存储受跨域限制。对象不存在时抛业务异常。
     */
    InputStream openStream(String storageKey);

    void delete(String storageKey);

    /**
     * 按前缀批量删除对象（解散家族时清理 Family/{familyId}/ 下全部数据）
     */
    void deleteByPrefix(String prefix);

    /** bizType 白名单：仅允许字母/数字/下划线/连字符，1-32 位（防止路径穿越与非法目录名） */
    java.util.regex.Pattern BIZ_TYPE_PATTERN = java.util.regex.Pattern.compile("^[a-zA-Z0-9_-]{1,32}$");

    /**
     * 生成对象存储键：Family/{familyId}/{bizType}/{category}/{yyyyMM}/{uuid}{ext}
     */
    default String buildStorageKey(MultipartFile file, String bizType, Long familyId, String category) {
        // bizType 参与目录结构拼接，必须先校验白名单，防止 "../" 等非法值造成路径穿越
        if (bizType == null || !BIZ_TYPE_PATTERN.matcher(bizType).matches()) {
            throw new com.family.heritage.exception.BizException(
                    com.family.heritage.common.ResultCode.PARAM_ERROR, "非法的业务类型");
        }
        String originalName = Optional.ofNullable(file.getOriginalFilename()).orElse("");
        String ext = "";
        int dotIndex = originalName.lastIndexOf('.');
        if (dotIndex >= 0) {
            ext = originalName.substring(dotIndex).toLowerCase();
        }
        String resolved = (category == null || category.isBlank()) ? categoryOf(ext) : category;
        return String.format("%s/%d/%s/%s/%s/%s%s",
                FAMILY_ROOT_DIR, familyId, bizType, resolved, LocalDate.now().format(MONTH_FORMAT),
                UUID.randomUUID().toString().replace("-", ""), ext);
    }

    /**
     * 按扩展名归类子目录（与博物馆 inferFileType 口径一致）
     */
    static String categoryOf(String extWithDot) {
        String ext = extWithDot.startsWith(".") ? extWithDot.substring(1) : extWithDot;
        return switch (ext) {
            case "jpg", "jpeg", "png", "webp", "gif" -> "image";
            case "mp4" -> "video";
            case "mp3", "m4a", "wav" -> "audio";
            case "pdf" -> "pdf";
            default -> "other";
        };
    }
}
