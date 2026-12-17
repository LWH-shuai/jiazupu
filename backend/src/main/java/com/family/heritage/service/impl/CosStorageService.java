package com.family.heritage.service.impl;

import com.family.heritage.exception.BizException;
import com.family.heritage.common.ResultCode;
import com.family.heritage.service.StorageService;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.http.HttpMethodName;
import com.qcloud.cos.model.COSObject;
import com.qcloud.cos.model.COSObjectSummary;
import com.qcloud.cos.model.DeleteObjectsRequest;
import com.qcloud.cos.model.ListObjectsRequest;
import com.qcloud.cos.model.ObjectListing;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.region.Region;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 腾讯云 COS 私有桶实现（生产环境）：
 * 上传走后端中转；访问走后端校验身份后签发短时效签名 URL（10 分钟）。
 * 备案期间即可使用（SDK 直连不依赖域名解析）。桶需配置 CORS（浏览器直接加载签名 URL 的图片/音视频）。
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "app.storage.type", havingValue = "cos")
public class CosStorageService implements StorageService {

    /** 签名有效期：调长后同一链接在有效期内可被浏览器 HTTP 缓存复用，减少 COS 回源流量 */
    private static final long URL_EXPIRE_MILLIS = 24 * 60 * 60 * 1000L;

    /** 签名 URL 缓存时长（比签名有效期短，留安全余量） */
    private static final long URL_CACHE_TTL_MILLIS = 20 * 60 * 60 * 1000L;

    /** 缓存上限防御：超过后整体清空（签名 URL 本地生成成本低） */
    private static final int URL_CACHE_MAX = 10_000;

    private final Map<String, CachedUrl> urlCache = new ConcurrentHashMap<>();

    private record CachedUrl(String url, long expireAt) {}

    @Value("${app.storage.cos.secret-id}")
    private String secretId;

    @Value("${app.storage.cos.secret-key}")
    private String secretKey;

    @Value("${app.storage.cos.region}")
    private String region;

    @Value("${app.storage.cos.bucket}")
    private String bucket;

    private COSClient cosClient;

    @PostConstruct
    public void init() {
        if (!StringUtils.hasText(secretId) || !StringUtils.hasText(secretKey)
                || !StringUtils.hasText(bucket)) {
            throw new IllegalStateException("COS 配置缺失：app.storage.cos.* 必须配置 secret-id/secret-key/bucket");
        }
        COSCredentials credentials = new BasicCOSCredentials(secretId, secretKey);
        ClientConfig clientConfig = new ClientConfig(new Region(region));
        cosClient = new COSClient(credentials, clientConfig);
        log.info("COS 存储已启用: bucket={}, region={}", bucket, region);
    }

    @PreDestroy
    public void destroy() {
        if (cosClient != null) {
            cosClient.shutdown();
        }
    }

    @Override
    public String upload(MultipartFile file, String bizType, Long familyId, String category) {
        validateFile(file);
        String key = buildStorageKey(file, bizType, familyId, category);
        try (InputStream inputStream = file.getInputStream()) {
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(file.getSize());
            metadata.setContentType(file.getContentType());
            cosClient.putObject(new PutObjectRequest(bucket, key, inputStream, metadata));
            return key;
        } catch (IOException e) {
            log.error("COS 上传失败: key={}", key, e);
            throw new BizException(ResultCode.SERVER_ERROR, "文件上传失败");
        }
    }

    @Override
    public String getAccessUrl(String storageKey) {
        // 缓存期内返回同一签名 URL：浏览器跨页面刷新命中 HTTP 缓存（含 304 协商缓存），
        // 避免每次请求都重新生成 URL 导致缓存失效、每次都回源下载
        long now = System.currentTimeMillis();
        CachedUrl cached = urlCache.get(storageKey);
        if (cached != null && cached.expireAt() > now) {
            return cached.url();
        }
        Date expiration = new Date(now + URL_EXPIRE_MILLIS);
        String url = cosClient.generatePresignedUrl(bucket, storageKey, expiration, HttpMethodName.GET).toString();
        if (urlCache.size() >= URL_CACHE_MAX) {
            urlCache.clear();
        }
        urlCache.put(storageKey, new CachedUrl(url, now + URL_CACHE_TTL_MILLIS));
        return url;
    }

    @Override
    public Optional<Resource> loadAsResource(String storageKey) {
        return Optional.empty();
    }

    @Override
    public InputStream openStream(String storageKey) {
        try {
            COSObject object = cosClient.getObject(bucket, storageKey);
            return object.getObjectContent();
        } catch (Exception e) {
            log.warn("COS 读取对象失败: key={}", storageKey, e);
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "文件不存在");
        }
    }

    @Override
    public void delete(String storageKey) {
        cosClient.deleteObject(bucket, storageKey);
    }

    @Override
    public void deleteByPrefix(String prefix) {
        ListObjectsRequest listRequest = new ListObjectsRequest();
        listRequest.setBucketName(bucket);
        listRequest.setPrefix(prefix);
        listRequest.setMaxKeys(1000);
        ObjectListing listing;
        do {
            listing = cosClient.listObjects(listRequest);
            List<String> keys = listing.getObjectSummaries().stream()
                    .map(COSObjectSummary::getKey)
                    .toList();
            if (!keys.isEmpty()) {
                // deleteObjects 单次最多 1000 个 key
                cosClient.deleteObjects(new DeleteObjectsRequest(bucket).withKeys(keys.toArray(new String[0])));
            }
            if (!listing.isTruncated()) {
                break;
            }
            listRequest.setMarker(listing.getNextMarker());
        } while (true);
    }

    /** 按类别的上传大小上限（字节）：图片 5MB / 视频 1GB / 音频 100MB / PDF 及其他 50MB（与前端限制一致） */
    private static final Map<String, Long> MAX_BYTES_BY_CATEGORY = Map.of(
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
