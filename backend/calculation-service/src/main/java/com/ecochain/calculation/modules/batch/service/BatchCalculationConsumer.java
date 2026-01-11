package com.ecochain.calculation.modules.batch.service;

import com.ecochain.calculation.config.RabbitMQConfig;
import com.ecochain.calculation.modules.batch.dto.BatchCalculationRequest;
import com.ecochain.calculation.modules.batch.dto.BatchCalculationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class BatchCalculationConsumer {

    private final BatchService batchService;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void receiveMessage(BatchCalculationRequest request) {
        log.info("Received batch calculation request. Processing async...");
        try {
            // Using join() here since we are already in an async listener thread
            CompletableFuture<BatchCalculationResponse> future = batchService.calculateBatch(request);
            BatchCalculationResponse response = future.join();

            log.info("Async Batch Calculation Completed.");
            log.info("Logistics items: {}", response.getLogistics() != null ? response.getLogistics().size() : 0);
            log.info("Energy items: {}", response.getEnergy() != null ? response.getEnergy().size() : 0);

            // In a real system, we would save this to a database or notify the user via
            // WebSocket/Email

        } catch (Exception e) {
            log.error("Error processing batch calculation request", e);
        }
    }
}
