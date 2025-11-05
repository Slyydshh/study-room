package com.ik.exam.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * description: 存储kimi交互的四个核心参数
 *              kimi api baseUrl
 *                       apikey
 *                       model
 *                       temperature
 */
@Data
@ConfigurationProperties(prefix = "kimi.api")
public class KimiApiProperties {
    private String baseUrl;
    private String apiKey;
    private String model;
    private Double temperature;  //温度是double类型
    private Integer maxTokens;  //设置响应的最大token 如果不设置可能出现返回结果不完整!
}
