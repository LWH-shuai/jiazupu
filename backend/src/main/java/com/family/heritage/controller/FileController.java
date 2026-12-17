package com.family.heritage.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.Result;
import com.family.heritage.common.ResultCode;
import com.family.heritage.dao.FamilyMemberDao;
import com.family.heritage.entity.FamilyMemberDO;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.service.StorageService;
import com.family.heritage.vo.FileUploadVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/**
 * 文件上传/访问：
 * - 上传：登录用户可用且必须是该家族成员（走后端中转，白名单校验 + UUID 重命名）
 * - 访问：家族目录（Family/{familyId}/...）仅家族成员可访问；头像与历史数据放行
 * - local 实现流式输出；cos 实现 302 到短时效签名 URL
 */
@Slf4j
@Tag(name = "文件")
@RestController
@RequestMapping("/v1/files")
@RequiredArgsConstructor
public class FileController {

    /** 允许的文件扩展名白名单 */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "webp", "gif", "pdf", "mp3", "mp4", "m4a", "wav");

    /** 允许显式指定的文件类别 */
    private static final Set<String> ALLOWED_CATEGORIES = Set.of("image", "video", "audio", "pdf");

    /** 大小上限（字节）：图片 5MB / 视频 1GB / 音频 100MB / 文档 50MB（与前端限制一致，后端兜底） */
    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    private static final long MAX_VIDEO_BYTES = 1024L * 1024 * 1024;
    private static final long MAX_AUDIO_BYTES = 100L * 1024 * 1024;
    private static final long MAX_PDF_BYTES = 50L * 1024 * 1024;

    private final StorageService storageService;
    private final FamilyMemberDao familyMemberDao;

    @Operation(summary = "上传文件（返回 storageKey 与访问地址）")
    @PostMapping
    public Result<FileUploadVO> upload(@RequestParam("file") MultipartFile file,
                                       @RequestParam("bizType") String bizType,
                                       @RequestParam("familyId") Long familyId,
                                       @RequestParam(value = "category", required = false) String category) {
        // 家族归属校验：防止向任意家族目录写入文件
        requireMember(familyId);
        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dotIndex = originalName.lastIndexOf('.');
        String ext = dotIndex >= 0 ? originalName.substring(dotIndex + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BizException(ResultCode.FILE_TYPE_NOT_ALLOWED);
        }
        // 文件类别由前端显式选择（image/video/audio/pdf），不再按扩展名自动识别
        if (category != null && !category.isBlank() && !ALLOWED_CATEGORIES.contains(category)) {
            throw new BizException(ResultCode.PARAM_ERROR, "不支持的文件类别");
        }
        // 后端兜底：按类别校验大小上限（防绕过前端限制直调接口）
        checkUploadSize(file.getSize(), ext, category);
        String storageKey = storageService.upload(file, bizType, familyId, category);
        return Result.ok(FileUploadVO.builder()
                .storageKey(storageKey)
                .accessUrl(storageService.getAccessUrl(storageKey))
                .build());
    }

    @Operation(summary = "访问文件（local 流式输出 / cos 302 签名 URL）")
    @GetMapping("/{*key}")
    public ResponseEntity<Resource> download(@PathVariable("key") String key) {
        // {*key} 捕获剩余多段路径（如 Family/2/museum/x.jpg），去掉前导斜杠得到对象键
        key = key.replaceFirst("^/", "");
        // 归属校验：家族目录仅家族成员可访问；avatars 与历史数据不做校验
        Long familyId = parseFamilyIdFromKey(key);
        if (familyId != null) {
            requireMember(familyId);
        }
        // local 实现：直接流式输出
        var resource = storageService.loadAsResource(key);
        if (resource.isPresent()) {
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + URLEncoder.encode(key.substring(key.lastIndexOf('/') + 1),
                                    StandardCharsets.UTF_8) + "\"")
                    .body(resource.get());
        }
        // cos 实现：302 到短时效签名 URL
        return ResponseEntity.status(302)
                .header(HttpHeaders.LOCATION, storageService.getAccessUrl(key))
                .build();
    }

    @Operation(summary = "文件原始内容同源代理（导出长图等场景，避免浏览器跨域取图受限）")
    @GetMapping("/raw/{*key}")
    public ResponseEntity<Resource> raw(@PathVariable("key") String key) {
        // {*key} 捕获剩余多段路径（如 /Family/2/avatar/x.jpg），去掉前导斜杠得到对象键
        key = key.replaceFirst("^/", "");
        // 归属校验与 /{key} 一致：家族目录仅家族成员可访问
        Long familyId = parseFamilyIdFromKey(key);
        if (familyId != null) {
            requireMember(familyId);
        }
        String filename = key.substring(key.lastIndexOf('/') + 1);
        return ResponseEntity.ok()
                .contentType(mediaTypeOf(key))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + URLEncoder.encode(filename, StandardCharsets.UTF_8) + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=86400")
                .body(new InputStreamResource(storageService.openStream(key)));
    }

    /** 按扩展名推断响应内容类型（导出转 dataURL 需要正确的 MIME） */
    private MediaType mediaTypeOf(String key) {
        String lower = key.toLowerCase(Locale.ROOT);
        int dot = lower.lastIndexOf('.');
        String ext = dot >= 0 ? lower.substring(dot + 1) : "";
        return switch (ext) {
            case "jpg", "jpeg" -> MediaType.IMAGE_JPEG;
            case "png" -> MediaType.IMAGE_PNG;
            case "gif" -> MediaType.IMAGE_GIF;
            case "webp" -> MediaType.parseMediaType("image/webp");
            case "pdf" -> MediaType.APPLICATION_PDF;
            case "mp4" -> MediaType.parseMediaType("video/mp4");
            case "mp3" -> MediaType.parseMediaType("audio/mpeg");
            case "m4a" -> MediaType.parseMediaType("audio/mp4");
            case "wav" -> MediaType.parseMediaType("audio/wav");
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }

    /** 按扩展名推断文件类别（前端未显式选择类别时兜底） */
    private String categoryOf(String ext) {
        return switch (ext) {
            case "jpg", "jpeg", "png", "webp", "gif" -> "image";
            case "mp4" -> "video";
            case "mp3", "m4a", "wav" -> "audio";
            case "pdf" -> "pdf";
            default -> "image";
        };
    }

    /** 上传大小兜底校验：未显式选类别时按扩展名推断 */
    private void checkUploadSize(long size, String ext, String category) {
        String cat = (category == null || category.isBlank()) ? categoryOf(ext) : category;
        long max = switch (cat) {
            case "video" -> MAX_VIDEO_BYTES;
            case "audio" -> MAX_AUDIO_BYTES;
            case "pdf" -> MAX_PDF_BYTES;
            default -> MAX_IMAGE_BYTES;
        };
        if (size > max) {
            throw new BizException(ResultCode.FILE_TOO_LARGE,
                    switch (cat) {
                        case "video" -> "视频最大 1GB";
                        case "audio" -> "音频最大 100MB";
                        case "pdf" -> "文档最大 50MB";
                        default -> "图片最大 5MB";
                    });
        }
    }

    /** 校验当前用户是该家族的有效成员 */
    private void requireMember(Long familyId) {
        Long userId = SecurityUtils.getUserId();
        Long count = familyMemberDao.selectCount(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getUserId, userId)
                .eq(FamilyMemberDO::getFamilyId, familyId)
                .eq(FamilyMemberDO::getStatus, 1));
        if (count == null || count == 0) {
            throw new BizException(ResultCode.NOT_FAMILY_MEMBER);
        }
    }

    /** 从 storageKey 解析家族 id（Family/{familyId}/...），非家族目录返回 null */
    private Long parseFamilyIdFromKey(String key) {
        if (!key.startsWith("Family/")) {
            return null;
        }
        try {
            return Long.parseLong(key.split("/")[1]);
        } catch (RuntimeException e) {
            // 伪造/非法 key 一律按不存在处理，不暴露家族信息
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "文件不存在");
        }
    }
}
