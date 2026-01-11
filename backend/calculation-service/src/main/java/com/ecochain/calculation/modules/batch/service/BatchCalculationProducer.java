package com.ecochain.calculation.modules.batch.service;

import com.ecochain.calculation.config.RabbitMQConfig;
import com.ecochain.calculation.modules.batch.dto.BatchCalculationRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class BatchCalculationProducer {

    private final RabbitTemplate rabbitTemplate;

    public void sendBatchCalculation(BatchCalculationRequest request) {
        log.info("Sending batch calculation request to queue...");
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, "calculation.batch.create", request);
        log.info("Message sent successfully.");
    }
}
