package com.family.heritage.utils;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.exception.CosClientException;
import com.qcloud.cos.exception.CosServiceException;
import com.qcloud.cos.http.HttpMethodName;
import com.qcloud.cos.model.*;
import com.qcloud.cos.region.Region;
import com.family.heritage.config.CosConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Date;
import java.util.UUID;

@Component
public class CosUtils {

    private static final Logger logger = LoggerFactory.getLogger(CosUtils.class);

    private final CosConfig cosConfig;
    private COSClient cosClient;

    @Autowired
    public CosUtils(CosConfig cosConfig) {
        this.cosConfig = cosConfig;
        initCOSClient();
    }

    /**
     * 初始化 COS 客户端
     */
    private void initCOSClient() {
        COSCredentials cred = new BasicCOSCredentials(cosConfig.getSecretId(), cosConfig.getSecretKey());
        Region region = new Region(cosConfig.getRegion());
        ClientConfig clientConfig = new ClientConfig(region);
        // 可设置超时时间、代理等
        // clientConfig.setConnectionTimeout(5000);
        this.cosClient = new COSClient(cred, clientConfig);
    }

    /**
     * 生成 COS 上的对象键（路径+文件名）
     * 示例：avatars/20240906/uuid_filename.jpg
     */
    private String generateKey(String directory, String originalFilename) {
        String timestamp = String.valueOf(System.currentTimeMillis());
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String extension = "";
        int dotIndex = originalFilename.lastIndexOf(".");
        if (dotIndex > 0) {
            extension = originalFilename.substring(dotIndex);
        }
        // 如果配置了 basePath，则加在目录前
        String base = cosConfig.getBasePath() != null ? cosConfig.getBasePath() : "";
        if (!base.isEmpty() && !base.startsWith("/")) {
            base = "/" + base;
        }
        if (!base.isEmpty() && base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/" + directory + "/" + timestamp + "_" + uuid + extension;
    }

    /**
     * 上传文件到 COS（通过 MultipartFile）
     * @param file 前端上传的文件
     * @param directory 存储目录（如 avatars、documents）
     * @return 文件访问 URL
     * @throws IOException
     */
    public String uploadFile(MultipartFile file, String directory) throws IOException {
        String key = generateKey(directory, file.getOriginalFilename());
        try (InputStream inputStream = file.getInputStream()) {
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(file.getSize());
            metadata.setContentType(file.getContentType());
            PutObjectRequest putObjectRequest = new PutObjectRequest(
                    cosConfig.getBucket(),
                    key,
                    inputStream,
                    metadata
            );
            // 设置公共读权限（如果桶是私有，则需生成临时 URL）
            putObjectRequest.setCannedAcl(CannedAccessControlList.PublicRead);

            PutObjectResult result = cosClient.putObject(putObjectRequest);
            logger.info("文件上传成功，ETag: {}", result.getETag());
            return getFileUrl(key);
        } catch (CosServiceException e) {
            logger.error("COS 上传失败", e);
            throw new IOException("COS 上传失败: " + e.getMessage(), e);
        }
    }

    /**
     * 删除 COS 上的文件
     * @param fileUrl 文件的完整 URL（或直接传 key）
     * @return true 表示删除成功
     */
    public boolean deleteFile(String fileUrl) {
        try {
            // 如果传入的是完整 URL，提取 key
            String key = extractKeyFromUrl(fileUrl);
            if (key == null) {
                // 如果无法提取，认为直接传入了 key
                key = fileUrl;
            }
            DeleteObjectRequest deleteRequest = new DeleteObjectRequest(cosConfig.getBucket(), key);
            cosClient.deleteObject(deleteRequest);
            logger.info("文件删除成功，key: {}", key);
            return true;
        } catch (CosServiceException  e) {
            logger.error("COS 删除失败", e);
            return false;
        }
    }

    /**
     * 从 URL 中提取对象键
     * 例如：https://bucket.cos.ap-guangzhou.myqcloud.com/avatars/123.jpg -> avatars/123.jpg
     */
    private String extractKeyFromUrl(String url) {
        try {
            java.net.URI uri = new java.net.URI(url);
            String path = uri.getPath();
            if (path != null && path.startsWith("/")) {
                return path.substring(1);
            }
            return path;
        } catch (Exception e) {
            logger.warn("无法从 URL 提取 key: {}", url);
            return null;
        }
    }

    /**
     * 获取文件的访问 URL（公开读桶直接返回，私有桶需生成预签名 URL）
     * @param key 对象键
     * @return 访问 URL
     */
    public String getFileUrl(String key) {
        // 如果桶为公有读，直接拼接
        return String.format("https://%s.cos.%s.myqcloud.com/%s",
                cosConfig.getBucket(),
                cosConfig.getRegion(),
                key);
    }

    /**
     * 生成预签名 URL（适用于私有桶，有效期默认 1 小时）
     * @param key 对象键
     * @param expirationSeconds 过期秒数
     * @return 临时 URL
     */
    public String generatePresignedUrl(String key, long expirationSeconds) {
        Date expiration = new Date(System.currentTimeMillis() + expirationSeconds * 1000);
        GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(
                cosConfig.getBucket(),
                key,
                HttpMethodName.GET
        );
        request.setExpiration(expiration);
        java.net.URL url = cosClient.generatePresignedUrl(request);
        return url.toString();
    }

    /**
     * 关闭 COS 客户端（在应用销毁时调用）
     */
    public void destroy() {
        if (cosClient != null) {
            cosClient.shutdown();
        }
    }
}