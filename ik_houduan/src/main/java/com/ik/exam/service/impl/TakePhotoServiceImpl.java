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

    // OCR客户端
    @Resource(name = "ocrClient")
    private ChatClient ocrClient;

    // 新增：用于向量化和存储
    @Resource
    private EmbeddingModel embeddingModel;

    @Resource(name = "vectorStore")
    private VectorStore vectorStore;


    @Override
    public Flux<String> imageToText(String inputMsg, MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            return Flux.error(new IllegalArgumentException("必须提供图片"));
        }

        byte[] imageBytes = file.getBytes();

        // 2. 确定正确的 MIME 类型
        MediaType mimeType = determineMimeType(file.getOriginalFilename(), file.getContentType());


        // =============== 第一步：用 OCR 模型提取题目文字 ===============
        String ocrText = ocrClient.prompt()
                .user(u -> {
                    u.text("请将图片中的题目内容准确转换为纯文本题目，保留所有数学符号、数字、关键信息和图片内容描述，用于后续解题。如果没有没有题目则直接返回'无题目重新上传'"); // 必须有 text！
                    u.media(new Media(mimeType, new ByteArrayResource(imageBytes)));
                })
                .call()
                .content()
                .trim();
        if (ocrText.equals("无题目重新上传")) {
            return Flux.error(new RuntimeException("请重新上传图片"));
        }




        if (ocrText == null || ocrText.isEmpty() || "[]".equals(ocrText) || "{}".equals(ocrText)) {
            log.warn("OCR 识别返回空内容，原始图片可能无效");
            return Flux.error(new RuntimeException("未能从图片中识别出有效题目内容，请上传清晰的题目图片"));
        }


        log.info("OCR 识别结果: {}", ocrText);

        // =============== 第二步：用 OCR 结果做去重检查 ===============
        List<Document> existingDocs = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(ocrText)
                        .topK(1)
                        .similarityThreshold(0.95f)
                        .build()
        );

        // =============== 第三步：RAG 检索（用 OCR 文本） ===============
        List<Document> similarDocuments = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(ocrText)
                        .topK(3)
                        .build()
        );


        // =============== 第四步：构建增强提示（用于 problemSolvingClient） ===============
        StringBuilder contextBuilder = new StringBuilder();
        contextBuilder.append("参考内容：\n");
        for (int i = 0; i < similarDocuments.size(); i++) {
            contextBuilder.append("[").append(i + 1).append("] ").append(similarDocuments.get(i).getText()).append("\n");
        }
        String references = contextBuilder.toString();

        String userQuestion = hasText(inputMsg) ? inputMsg : "请解答上述题目";
        String fullPrompt = "参考内容（可能为空）：\n" + references + "\n\n题目内容：\n" + ocrText + "\n\n用户补充说明：" + userQuestion;

        // =============== 第五步：用 problemSolvingClient 生成标准 HTML 答案（流式） ===============
        // Flux<String> answerStream = multimodalChatClient.prompt()
        //         .user(fullPrompt)
        //         .stream()
        //         .content()
        //         .doOnCancel(() -> log.info("用户已取消 imageToText 的 AI 生成"));
        Flux<String> answerStream = multimodalChatClient.prompt()
                .user(u -> {
                    u.text(fullPrompt); // 包含 OCR 文本、RAG、用户说明
                    u.media(new Media(mimeType, new ByteArrayResource(imageBytes))); // 仍然传原图！
                })
                .stream()
                .content()
                .doOnCancel(() -> log.info("用户已取消 imageToText 的 AI 生成"))
                .cache();

        // =============== 第六步：异步存储 OCR 文本 + 完整答案（仅当未重复） ===============
        if (existingDocs.isEmpty()) {
            answerStream
                    .collect(StringBuilder::new, StringBuilder::append)
                    .map(StringBuilder::toString)
                    .doOnSuccess(finalAnswer -> {
                        log.info("AI 生成的完整 HTML 答案长度: {} 字符", finalAnswer.length());

                        String fullContent = "题目（OCR）：" + ocrText +
                                "\n用户说明：" + (hasText(inputMsg) ? inputMsg : "无") +
                                "\n解答：" + finalAnswer;

                        List<Document> docsToStore = List.of(
                                Document.builder()
                                        .id("ocr_q_" + UUID.randomUUID())
                                        .text(ocrText) // ← 核心：用 OCR 文本做向量嵌入
                                        .metadata(Collections.singletonMap("type", "ocr_question"))
                                        .build(),
                                Document.builder()
                                        .id("ocr_qa_" + UUID.randomUUID())
                                        .text(fullContent)
                                        .metadata(Collections.singletonMap("type", "ocr_qa"))
                                        .build()
                        );
                        vectorStore.add(docsToStore);
                        log.info("✅ 已将 OCR 题目及答案存入向量库");
                    })
                    .onErrorResume(e -> {
                        log.error("❌ 向量库存储失败", e);
                        return Mono.empty();
                    })
                    .subscribe(); // 异步执行
        } else {
            log.info("⚠️ 相同题目已存在，跳过存储");
        }

        return answerStream;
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

    /**
     * 辅助方法：判断字符串是否有有效内容
      */
    private boolean hasText(String str) {
        return str != null && !str.trim().isEmpty();
    }
}