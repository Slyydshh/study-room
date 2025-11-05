package com.ik.exam.service;


import com.ik.exam.vo.AiGenerateRequestVo;

/**
 * Kimi AI服务接口
 * 用于调用Kimi API生成题目
 */
public interface KimiAiService {

    String buildPrompt(AiGenerateRequestVo requestVo);

    /**
     * 封装请求kimi模型的方法
     * @param prompt  提示词
     * @return        模型反馈的结果
     */
    String callKimiAI(String prompt) throws InterruptedException;
} 