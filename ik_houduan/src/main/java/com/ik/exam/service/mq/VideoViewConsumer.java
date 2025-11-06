package com.ik.exam.service.mq;

import com.ik.exam.mapper.VideoMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class VideoViewConsumer {

    @Autowired
    private VideoMapper videoMapper;

    @RabbitListener(queues = "video.view.queue")
    public void handleViewRecord(Long videoId) {
        videoMapper.incrementViewCount(videoId);
    }
}