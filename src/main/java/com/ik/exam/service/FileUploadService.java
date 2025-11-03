package com.ik.exam.service;


import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 文件上传服务
 * 支持MinIO和本地文件存储两种方式
 */

public interface FileUploadService {
    Map<String, Object> uploadFile(MultipartFile file, String dir);

} 