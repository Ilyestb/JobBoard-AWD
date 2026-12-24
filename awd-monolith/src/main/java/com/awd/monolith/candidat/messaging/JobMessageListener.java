package com.awd.monolith.candidat.messaging;

import com.awd.monolith.common.config.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class JobMessageListener {

    private static final Logger logger = LoggerFactory.getLogger(JobMessageListener.class);

    @RabbitListener(queues = RabbitMQConfig.JOB_QUEUE)
    public void receiveJobNotification(String message) {
        logger.info("Notification reçue par le module Candidat : {}", message);
    }
}
