package com.ik.exam.controller;


import com.ik.exam.service.TakePhotoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;




@Slf4j
@RestController
@RequestMapping("/api/photo-search")
@CrossOrigin
public class TakePhotoController {

    @Autowired
    private TakePhotoService takePhotoService;


    /**
     * 获取图片信息,获取图片信息并返回给前端,图生文
     */
    @PostMapping("/imageToText")
    public Flux<String> imageToText(@RequestParam String inputMsg, @RequestParam MultipartFile file) throws Exception {

        return takePhotoService.imageToText(inputMsg, file);

    }


    /**
     * 获取图片信息,获取图片信息并返回给前端,文生文
     */
    @GetMapping(value = "/textToText", produces = "text/html;charset=utf-8")
    public Flux<String> textToText(@RequestParam(name = "msg", required = false) String msg) throws Exception {

        return takePhotoService.textToText(msg);

    }

}