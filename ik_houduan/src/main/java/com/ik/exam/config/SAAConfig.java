package com.ik.exam.config;

import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.io.Resource;

@Configuration
@RequiredArgsConstructor
public class SAAConfig {

    @Value("${spring.ai.dashscope.api-key}")
    private String apiKey;
    @Value("classpath:/prompttemplate/template.txt")
    private Resource template;

    // private final String QWEN_VL_OCR = "qwen-vl-ocr";
    private final String QWEN_PLUS = "qwen-plus";
    // private final String QVQ_72B_PREVIEW = "qvq-72b-preview";
    // private final String QWEN_VL_PLUS = "qwen-vl-plus";
    // private final String QVQ_MAX = "qvq-plus";
    private final String QWEN_VL_MAX = "qwen-vl-max-latest";

    // @Qualifier("qwenVlMaxModel")
    // private final ChatModel chatModel;


    // @Bean
    // public ChatClient chatClient() {
    //     return ChatClient.builder(chatModel)
    //             // 定义助手的默认行为和风格
    //             .defaultSystem(template)
    //             .build();
    // }


    @Bean
    public DashScopeApi dashScopeApi() {
        return DashScopeApi.builder()
                .apiKey(apiKey)
                .build();
    }


    @Bean("qwenVlMaxModel")
    public ChatModel qwenVlMaxModel(DashScopeApi dashScopeApi) {
        return DashScopeChatModel.builder()
                .dashScopeApi(dashScopeApi)
                .defaultOptions(DashScopeChatOptions.builder()
                        .withModel(QWEN_VL_MAX)
                        .withMultiModel( true)  // 多模态模型,必须设置!!!!!!!
                        .withEnableSearch( true)
                        .withEnableThinking(false)
                        .withTemperature(0.5) // 多模态模型，平衡精度和创意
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
                        .build())
                .build();
    }



    /**
     * 多模态模型配置
     */
    // @Bean(name = "ocrModel")
    // public ChatModel ocrModel(DashScopeApi dashScopeApi) {
    //     return DashScopeChatModel.builder()
    //             .dashScopeApi(dashScopeApi)
    //             .defaultOptions(DashScopeChatOptions.builder()
    //                     .withModel(QWEN_VL_OCR)  // 使用专门的OCR模型
    //                     .build())
    //             .build();
    // }

    // @Bean(name = "ocrClient")
    // public ChatClient ocrClient(@Qualifier("ocrModel") ChatModel chatModel) {
    //     return ChatClient.builder(chatModel)
    //             // 移除 defaultSystem，让模型更专注于图像识别
    //             .build();
    // }

    /**
     * 问题解答客户端
     */
    @Bean(name = "problemSolvingClient")
    public ChatClient problemSolvingClient(@Qualifier("qwenPlusModel") ChatModel chatModel) {
        return ChatClient.builder(chatModel)
                .defaultSystem(template)
                .build();
    }

    @Bean("multimodalChatClient")
    public ChatClient multimodalChatClient(@Qualifier("qwenVlMaxModel") ChatModel chatModel) {
        return ChatClient.builder(chatModel)
                .defaultSystem(template)
                .build();
    }
}