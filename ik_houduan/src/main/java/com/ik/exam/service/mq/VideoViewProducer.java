package com.ik.exam.service.mq;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class VideoViewProducer {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    public void sendViewRecord(Long videoId) {
        rabbitTemplate.convertAndSend("video.view.exchange", "video.view.routing.key", videoId);
    }
}