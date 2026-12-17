package com.family.heritage.service.impl;

import com.family.heritage.exception.BizException;
import com.family.heritage.common.ResultCode;
import com.family.heritage.service.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * 本地磁盘存储实现（开发环境）
 * 目录结构：{baseDir}/Family/{familyId}/{bizType}/{category}/{yyyyMM}/{uuid}.{ext}
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "app.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalStorageService implements StorageService {

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyyMM");

    @Value("${app.storage.local.dir:./uploads}")
    private String baseDir;

    @Override
    public String upload(MultipartFile file, String bizType, Long familyId, String category) {
        validateFile(file);
        String key = buildStorageKey(file, bizType, familyId, category);
        try {
            Path target = resolvePath(key);
            Files.createDirectories(target.getParent());
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return key;
        } catch (IOException e) {
            log.error("文件保存失败: key={}", key, e);
            throw new BizException(ResultCode.SERVER_ERROR, "文件保存失败");
        }
    }

    @Override
    public String getAccessUrl(String storageKey) {
        return "/api/v1/files/" + storageKey;
    }

    @Override
    public Optional<Resource> loadAsResource(String storageKey) {
        Path path = resolvePath(storageKey);
        if (!Files.exists(path)) {
            return Optional.empty();
        }
        return Optional.of(new FileSystemResource(path));
    }

    @Override
    public java.io.InputStream openStream(String storageKey) {
        try {
            return Files.newInputStream(resolvePath(storageKey));
        } catch (java.io.IOException e) {
            throw new com.family.heritage.exception.BizException(
                    com.family.heritage.common.ResultCode.CONTENT_NOT_FOUND, "文件不存在");
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            Files.deleteIfExists(resolvePath(storageKey));
        } catch (IOException e) {
            log.warn("文件删除失败: key={}", storageKey, e);
        }
    }

    @Override
    public void deleteByPrefix(String prefix) {
        Path dir = resolvePath(prefix.endsWith("/") ? prefix : prefix + "/");
        if (!Files.exists(dir)) {
            return;
        }
        try (java.util.stream.Stream<Path> paths = Files.walk(dir)) {
            // 先删文件再删目录
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.delete(path);
                } catch (IOException e) {
                    log.warn("文件删除失败: path={}", path, e);
                }
            });
        } catch (IOException e) {
            log.warn("目录清理失败: prefix={}", prefix, e);
        }
    }

    /**
     * 防止路径穿越：key 规范化后必须仍在 baseDir 内
     */
    private Path resolvePath(String storageKey) {
        Path base = Paths.get(baseDir).toAbsolutePath().normalize();
        Path target = base.resolve(storageKey).normalize();
        if (!target.startsWith(base)) {
            throw new BizException(ResultCode.PARAM_ERROR, "非法的文件路径");
        }
        return target;
    }

    /** 按类别的上传大小上限（字节）：图片 5MB / 视频 1GB / 音频 100MB / PDF 及其他 50MB（与前端限制一致） */
    private static final java.util.Map<String, Long> MAX_BYTES_BY_CATEGORY = java.util.Map.of(
            "image", 5L * 1024 * 1024,
            "video", 1024L * 1024 * 1024,
            "audio", 100L * 1024 * 1024,
            "pdf", 50L * 1024 * 1024,
            "other", 50L * 1024 * 1024);

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "文件不能为空");
        }
        // 按扩展名归类（与 StorageService.categoryOf 口径一致）后按类别校验大小上限
        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dotIndex = originalName.lastIndexOf('.');
        String extWithDot = dotIndex >= 0 ? originalName.substring(dotIndex) : "";
        String category = StorageService.categoryOf(extWithDot);
        long max = MAX_BYTES_BY_CATEGORY.getOrDefault(category, 50L * 1024 * 1024);
        if (file.getSize() > max) {
            throw new BizException(ResultCode.FILE_TOO_LARGE);
        }
    }
}
