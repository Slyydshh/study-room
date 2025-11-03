package com.ik.exam.service.impl;

import com.ik.exam.service.FileUploadService;
import com.ik.exam.utils.OSSUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

@Service
public class FileUploadServiceImpl implements FileUploadService {

    @Autowired
    private OSSUtil ossUtil;

    @Override
    public Map<String, Object> uploadFile(MultipartFile file, String dir) {
        Map<String, Object> result = new HashMap<>();
        try (InputStream inputStream = file.getInputStream()) {
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null || originalFilename.isEmpty()) {
                throw new RuntimeException("文件名不能为空");
            }

            // 生成唯一文件名（避免重复）
            String fileName = System.currentTimeMillis() + "_" + originalFilename;
            String fileUrl = ossUtil.uploadFile(inputStream, dir + fileName);
            result.put("url", fileUrl);
            if (fileUrl == null || fileUrl.isEmpty()) {
                throw new RuntimeException("文件上传失败：未获取到有效URL");
            }
            result.put("url", fileUrl);
            result.put("name", originalFilename);
            result.put("size", file.getSize());
            result.put("success", true);
        } catch (IOException e) {
            result.put("success", false);
            result.put("message", "文件上传失败：" + e.getMessage());
        }
        return result;
    }


}