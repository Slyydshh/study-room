package com.ik.exam.service;

import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.io.IOException;

public interface TakePhotoService {
    /**
     * 获取图片信息,获取图片信息并返回给前端,图生文
     */
    Flux<String> imageToText(String inputMsg, MultipartFile file) throws IOException;

    /**
     * 获取图片信息,获取图片信息并返回给前端,文生文
     */
    Flux<String> textToText(String msg);
}
