package com.ik.exam.utils;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.ObjectMetadata;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.net.URI;

@Slf4j
@Component
public class OSSUtil {

    @Value("${aliyun.oss.endpoint}")
    private String endpoint;

    @Value("${aliyun.oss.access-key-id}")
    private String accessKeyId;

    @Value("${aliyun.oss.access-key-secret}")
    private String accessKeySecret;

    @Value("${aliyun.oss.bucket-name}")
    private String bucketName;



    public String uploadFile(InputStream inputStream, String fileName) {
        if (inputStream == null || fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("输入流或文件名不能为空");
        }

        try (InputStream is = inputStream) {
            OSS ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
            try {
                String objectKey = fileName;
                // 设置元数据
                ObjectMetadata metadata = new ObjectMetadata();
                metadata.setContentType(getContentType(fileName));
                metadata.setContentLength(is.available());

                ossClient.putObject(bucketName, objectKey, is, metadata);

                // 构造访问URL
                String host = endpoint.startsWith("https://") ? endpoint.substring(8) :
                        endpoint.startsWith("http://") ? endpoint.substring(7) : endpoint;
                return "https://" + bucketName + "." + host + "/" + objectKey;

            } finally {
                ossClient.shutdown();
            }
        } catch (Exception e) {
            log.error("OSS上传失败: ", e);
            throw new RuntimeException("文件上传失败：" + e.getMessage());
        }
    }

    private String getContentType(String fileName) {
        String suffix = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        switch (suffix) {
            case "mp4": return "video/mp4";
            case "jpg": case "jpeg": return "image/jpeg";
            case "png": return "image/png";
            default: return "application/octet-stream";
        }
    }

    public void deleteFile(String fileUrl) {
        if (fileUrl == null || fileUrl.trim().isEmpty()) {
            return; // 忽略空文件
        }

        try {
            URI uri = URI.create(fileUrl);
            String objectKey = uri.getPath();

            if (objectKey == null || objectKey.isEmpty()) {
                objectKey = "/";
            }

            // 移除前导斜杠
            objectKey = objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;

            OSS ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
            try {
                ossClient.deleteObject(bucketName, objectKey);
            } finally {
                ossClient.shutdown();
            }
        } catch (Exception e) {
            log.error("Failed to delete file from OSS: {}", fileUrl, e);
            throw new RuntimeException("OSS 删除失败: " + e.getMessage());
        }
    }
}