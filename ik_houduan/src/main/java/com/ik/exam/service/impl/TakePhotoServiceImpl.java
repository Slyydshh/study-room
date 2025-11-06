package com.ik.exam.service.impl;

import com.ik.exam.service.TakePhotoService;
import io.reactivex.rxjava3.processors.ReplayProcessor;
import jakarta.annotation.Resource;
import lombok.Value;
import org.springframework.ai.document.Document;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.content.Media;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.ConnectableFlux;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class TakePhotoServiceImpl implements TakePhotoService {


    // 聊天客户端，用于处理问题解答请求。
    @Resource(name = "problemSolvingClient")
    private ChatClient problemSolvingClient;

    // 聊天客户端，用于处理多模态请求。
    @Resource(name = "multimodalChatClient")
    private ChatClient multimodalChatClient;

    // 新增：用于向量化和存储
    @Resource
    private EmbeddingModel embeddingModel;

    @Resource(name = "vectorStore")
    private VectorStore vectorStore;


    @Override
    public Flux<String> imageToText(String inputMsg, MultipartFile file) throws IOException {
        boolean hasFile = file != null && !file.isEmpty();
        boolean hasText = inputMsg != null && !inputMsg.trim().isEmpty();

        if (!hasFile && !hasText) {
            return Flux.error(new IllegalArgumentException("图片或问题内容至少需提供一项"));
        }

        if (!hasFile) {
            // 只有文本
            return textToText(inputMsg);
        }

        byte[] imageBytes = file.getBytes();

        // 2. 确定正确的 MIME 类型
        MediaType mimeType = determineMimeType(file.getOriginalFilename(), file.getContentType());

        // 1. 检查是否已存在相同问题的文档（去重）
        List<Document> existingDocs = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(inputMsg)
                        .topK(1)
                        .similarityThreshold(0.95f) // 高相似度阈值
                        .build()
        );

        // 2. 检索相关文档用于RAG
        List<Document> similarDocuments = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(inputMsg)
                        .topK(3)
                        .build()
        );

        // 3. 构建增强提示
        StringBuilder contextBuilder = new StringBuilder();
        contextBuilder.append("基于以下参考内容回答问题（包含图片信息）:\n");
        for (int i = 0; i < similarDocuments.size(); i++) {
            Document doc = similarDocuments.get(i);
            contextBuilder.append("参考").append(i + 1).append(":\n").append(doc.getText()).append("\n\n");
        }
        contextBuilder.append("问题: ").append(inputMsg).append("\n");
        contextBuilder.append("请根据上述参考内容和提供的图片回答问题。如果参考内容不相关，请基于图片内容直接回答问题:");
        String enhancedPrompt = contextBuilder.toString();


        Flux<String> cachedStream = multimodalChatClient.prompt()
                .user(u -> {
                    u.text(enhancedPrompt);
                    u.media(new Media(
                            mimeType,
                            new ByteArrayResource(imageBytes)
                    ));
                })
                .stream()
                .content()
                .doOnCancel(() -> log.info("用户已取消 imageToText的AI 生成"));// 取消生成

        // 6. 异步收集完整结果并存入向量数据库（带去重检查）
        if (existingDocs.isEmpty()) {
            cachedStream
                    .collect(StringBuilder::new, StringBuilder::append)
                    .map(StringBuilder::toString)
                    .doOnSuccess(result -> {
                        log.info("AI生成的完整结果：{}", result);

                        // 构建包含图片描述的完整内容
                        String fullContent = "问题（含图片）：" + inputMsg + "\n解答：" + result;

                        List<Document> documents = List.of(
                                Document.builder().id("img_q_" + UUID.randomUUID()).text(inputMsg).build(),
                                Document.builder().id("img_a_" + UUID.randomUUID()).text(fullContent).build()
                        );
                        vectorStore.add(documents);
                        log.info("已将图片问答对添加到向量数据库");
                    })
                    .onErrorResume(e -> {
                        log.error("向量库存储失败", e);
                        return Mono.empty();
                    })
                    .subscribe(); // 异步执行，不阻塞
        } else {
            log.info("相同图片问题已存在，跳过向量库存储");
        }

        return cachedStream;
    }

    @Override
    public Flux<String> textToText(String msg) {
        // 1. 检查是否已存在相同内容的文档（去重）
        List<Document> existingDocs = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(msg)
                        .topK(1)
                        .similarityThreshold(0.95f) // 高相似度阈值
                        .build()
        );
        // 2. 仅当没有高度相似的文档时才进行检索;
        List<Document> similarDocuments = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(msg)
                        .topK(3)
                        .build()
        );

        // 3. 构建增强提示
        StringBuilder contextBuilder = new StringBuilder();
        contextBuilder.append("基于以下参考内容回答问题:\n");
        for (int i = 0; i < similarDocuments.size(); i++) {
            Document doc = similarDocuments.get(i);
            contextBuilder.append("参考").append(i + 1).append(":\n").append(doc.getText()).append("\n\n");
        }
        contextBuilder.append("问题: ").append(msg).append("\n");
        contextBuilder.append("请根据上述参考内容回答问题。如果参考内容不相关，请直接回答问题:");
        String enhancedPrompt = contextBuilder.toString();

        // 3. 创建AI响应流
        Flux<String> contentStream = problemSolvingClient.prompt()
                .user(enhancedPrompt)
                .stream()
                .content()
                .doOnCancel(() -> log.info("用户已取消 textToText的AI 生成"));

        // 4. 使用cache()缓存流内容
        Flux<String> cachedStream = contentStream.cache();

        // 5. 异步收集完整结果并存入向量数据库
        if (existingDocs.isEmpty()) {
            cachedStream
                    .collect(StringBuilder::new, StringBuilder::append)
                    .map(StringBuilder::toString)
                    .doOnSuccess(result -> {
                        log.info("AI生成的完整结果：{}", result);
                        List<Document> documents = List.of(
                                Document.builder().text(msg).build(),
                                Document.builder().text(result).build()
                        );
                        vectorStore.add(documents);
                        log.info("已将文档添加到向量数据库");
                    })
                    .onErrorResume(e -> {
                        log.error("向量库存储失败", e);
                        return Mono.empty();
                    })
                    .subscribe(); // 异步执行，不阻塞
        } else {
            log.info("相同问题已存在，跳过向量库存储");
        }
        // 6. 返回缓存的流给客户端
        return cachedStream;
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