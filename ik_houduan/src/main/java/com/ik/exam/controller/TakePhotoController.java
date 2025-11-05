package com.ik.exam.controller;


import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.content.Media;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;


@Slf4j
@RestController
@RequestMapping("/api/photo-search")
@CrossOrigin
public class TakePhotoController {

    // 聊天客户端，用于处理问题解答请求。
    @Resource(name = "problemSolvingClient")
    private ChatClient problemSolvingClient;

    // 聊天客户端，用于处理多模态请求。
    @Resource(name = "multimodalChatClient")
    private ChatClient multimodalChatClient;

    /**
     * 获取图片信息,获取图片信息并返回给前端,图生文
     */
    @PostMapping("/imageToText")
    public Flux<String> imageToText(@RequestParam String inputMsg, @RequestParam MultipartFile file) throws Exception {

        byte[] imageBytes = file.getBytes();

        // 2. 确定正确的 MIME 类型
        MediaType mimeType = determineMimeType(file.getOriginalFilename(), file.getContentType());

        return multimodalChatClient.prompt()
                .user(u -> {
                    u.text(inputMsg);
                    u.media(new Media(
                            mimeType,
                            new ByteArrayResource(imageBytes)
                    ));
                })
                .stream()
                .content();
    }


    /**
     * 获取图片信息,获取图片信息并返回给前端,文生文
     */
    @GetMapping(value = "/textToText", produces = "text/html;charset=utf-8")
    public Flux<String> textToText(@RequestParam(name = "msg", required = false, defaultValue = "1+1=多少?") String msg) throws Exception {
        Flux<String> content = problemSolvingClient.prompt()
                .user(msg)
                .stream()
                .content();
        log.info("content2：{}", content);
        return content;
    }


    /**
     * 根据文件名和内容类型确定MimeType
     */
    private MediaType determineMimeType(String filename, String contentType) {
        if (filename == null) {
            filename = "";
        }
        String lowerFilename = filename.toLowerCase();

        // 优先根据文件扩展名判断
        if (lowerFilename.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        } else if (lowerFilename.endsWith(".jpg") || lowerFilename.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        } else if (lowerFilename.endsWith(".gif")) {
            return MediaType.IMAGE_GIF;
        } else if (lowerFilename.endsWith(".bmp")) {
            return MediaType.valueOf("image/bmp");
        } else if (lowerFilename.endsWith(".webp")) {
            return MediaType.valueOf("image/webp");
        }

        // 其次根据contentType判断
        if (contentType != null) {
            if (contentType.contains("image/png")) {
                return MediaType.IMAGE_PNG;
            } else if (contentType.contains("image/jpeg") || contentType.contains("image/jpg")) {
                return MediaType.IMAGE_JPEG;
            } else if (contentType.contains("image/gif")) {
                return MediaType.IMAGE_GIF;
            } else if (contentType.contains("image/bmp")) {
                return MediaType.valueOf("image/bmp");
            } else if (contentType.contains("image/webp")) {
                return MediaType.valueOf("image/webp");
            }
        }

        // 默认回退
        return MediaType.IMAGE_PNG;
    }
}