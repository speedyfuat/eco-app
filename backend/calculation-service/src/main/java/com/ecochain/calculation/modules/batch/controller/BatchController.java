package com.ecochain.calculation.modules.batch.controller;

import com.ecochain.calculation.modules.batch.dto.BatchCalculationRequest;
import com.ecochain.calculation.modules.batch.dto.BatchCalculationResponse;
import com.ecochain.calculation.modules.batch.service.BatchCalculationProducer;
import com.ecochain.calculation.modules.batch.service.BatchService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/v1/calculate/batch")
public class BatchController {

    private final BatchService batchService;
    private final BatchCalculationProducer batchProducer;

    public BatchController(BatchService batchService,
            BatchCalculationProducer batchProducer) {
        this.batchService = batchService;
        this.batchProducer = batchProducer;
    }

    @PostMapping
    public CompletableFuture<ResponseEntity<BatchCalculationResponse>> calculateBatch(
            @Valid @RequestBody BatchCalculationRequest request) {
        return batchService.calculateBatch(request)
                .thenApply(ResponseEntity::ok);
    }

    @PostMapping("/async")
    public ResponseEntity<String> calculateBatchAsync(
            @Valid @RequestBody BatchCalculationRequest request) {
        batchProducer.sendBatchCalculation(request);
        return ResponseEntity.accepted()
                .body("Batch calculation submitted successfully for asynchronous processing.");
    }
}
