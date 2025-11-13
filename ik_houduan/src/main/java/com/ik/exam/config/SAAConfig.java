package com.ik.exam.config;

import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

@Configuration
@RequiredArgsConstructor
public class SAAConfig {

    @Value("${spring.ai.dashscope.api-key}")
    private String apiKey;

    // @Value("classpath:/prompttemplate/template.txt")
    // private Resource template;

    private final String QWEN_VL_OCR = "qwen-vl-ocr";
    private final String QWEN_PLUS = "qwen-plus";
    // private final String QVQ_72B_PREVIEW = "qvq-72b-preview";
    private final String QWEN_VL_PLUS = "qwen-vl-plus";
    // private final String QVQ_MAX = "qvq-plus";
    // private final String QWEN_VL_MAX = "qwen-vl-max-latest";

    // @Qualifier("qwenVlMaxModel")
    // private final ChatModel chatModel;

    private final ResourceLoader resourceLoader;



    @Bean
    public DashScopeApi dashScopeApi() {
        return DashScopeApi.builder()
                .apiKey(apiKey)
                .build();
    }


    /**
     * 加载系统提示模板
     */
    @Bean
    @DependsOn("dashScopeApi")
    public Resource templateResource() {
        return resourceLoader.getResource("classpath:/prompttemplate/template.txt");
    }

    // ✅ 关键：创建持久化的StreamAdvisor
    // @Bean
    // public StreamAdvisor persistentStreamAdvisor() {
    //     return new StreamAdvisor();
    // }


    @Bean("qwenVlMaxModel")
    public ChatModel qwenVlMaxModel(DashScopeApi dashScopeApi) {
        return DashScopeChatModel.builder()
                .dashScopeApi(dashScopeApi)
                .defaultOptions(DashScopeChatOptions.builder()
                        .withModel(QWEN_VL_PLUS)
                        .withMultiModel( true)  // 多模态模型,必须设置!!!!!!!
                        .withEnableSearch( true)
                        .withEnableThinking(false)
                        .withTemperature(0.5) // 多模态模型，平衡精度和创意
                                .withMaxToken(3000)
                        // .withMaxToken(2000)
                        .build())
                .build();
    }

    /**
     * 通用聊天模型
     */
    @Bean(name = "qwenPlusModel")
    public ChatModel qwenPlusModel(DashScopeApi dashScopeApi) {
        return DashScopeChatModel.builder()
                .dashScopeApi(dashScopeApi)
                .defaultOptions(DashScopeChatOptions.builder()
                        .withModel(QWEN_PLUS)
                        .withEnableSearch( true)
                        .withEnableThinking(false)
                        .withTemperature(0.5) // 适中的创造性
                        .withMaxToken(3000)
                        // .withMaxToken(1500)
                        .build())
                .build();
    }

    /**
     * OCR模型
     */
    @Bean("qwenVlOcrModel")
    public ChatModel qwenVlOcrModel(DashScopeApi dashScopeApi) {
        return DashScopeChatModel.builder()
                .dashScopeApi(dashScopeApi)
                .defaultOptions(DashScopeChatOptions.builder()
                        .withModel(QWEN_VL_OCR) // 专用于 OCR
                        .withMultiModel(true)
                        .withEnableSearch( true)
                        .withEnableThinking(false)
                        .withMaxToken(1000)
                        .build())
                .build();
    }


    /**
     * ocrClient
     */
    @Bean("ocrClient")
    public ChatClient ocrClient(@Qualifier("qwenVlOcrModel") ChatModel model) {
        return ChatClient.builder(model)
                .defaultSystem("请将图片中的题目内容准确转换为纯文本题目，保留所有数学符号、数字、关键信息和图片内容描述，用于后续解题。如果没有没有题目则直接返回'无题目重新上传'")
                .build();
    }



    /**
     * 问题解答客户端
     */
    @Bean(name = "problemSolvingClient")
    @DependsOn({"qwenVlMaxModel", "templateResource"})
    public ChatClient problemSolvingClient(@Qualifier("qwenPlusModel") ChatModel chatModel,
                                           @Qualifier("templateResource") Resource template) {
        return ChatClient.builder(chatModel)
                .defaultSystem(template)
                .defaultAdvisors()
                .build();
    }

    @Bean("multimodalChatClient")
    @DependsOn({"qwenVlMaxModel", "templateResource"})
    public ChatClient multimodalChatClient(@Qualifier("qwenVlMaxModel") ChatModel chatModel,
                                           @Qualifier("templateResource") Resource template) {
        return ChatClient.builder(chatModel)
                .defaultSystem(template)
                .defaultAdvisors()
                .build();
    }
}