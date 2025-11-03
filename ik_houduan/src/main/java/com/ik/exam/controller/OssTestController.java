package com.ik.exam.controller;

import com.aliyun.oss.OSS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

/**
 * oss上传文件测试
 */
@RestController
@RequestMapping("/fileTest")
public class OssTestController {

    @Autowired
    private OSS ossClient;

    @Value("${aliyun.oss.bucket-name}")
    private String bucketName;

    @Value("${aliyun.oss.endpoint}")
    private String endpoint;

    /**
     * 上传任意文件到 OSS，保留原始文件名和类型
     */
    @PostMapping("/uploadFile")
    public String uploadFile(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return "文件为空";
        }

        try {
            // 原始文件名（如 "report.pdf"）
            String originalFilename = file.getOriginalFilename();
            // 为避免重名，可加 UUID 前缀（可选）
            String objectName = "uploads/" + UUID.randomUUID() + "_" + originalFilename;

            // 获取文件的 MIME 类型（如 "image/jpeg", "application/pdf"）
            String contentType = file.getContentType();

            // 上传到 OSS，同时指定 contentType
            ossClient.putObject(bucketName, objectName, file.getInputStream());

            // 生成访问 URL（要求 Bucket 是公共读）
            String url = "https://" + bucketName + "." + endpoint + "/" + objectName;
            System.out.println("上传成功，访问地址：" + url);
            return "上传成功！访问地址: " + url;

        } catch (IOException e) {
            e.printStackTrace();
            return "上传失败: " + e.getMessage();
        }
    }
}