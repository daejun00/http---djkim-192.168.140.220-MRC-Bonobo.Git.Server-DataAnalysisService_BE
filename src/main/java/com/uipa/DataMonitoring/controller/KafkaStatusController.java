package com.uipa.DataMonitoring.controller;

import com.uipa.DataMonitoring.kafka.KafkaService;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class KafkaStatusController {

    private final KafkaService kafkaService;

    @GetMapping("/api/kafkaStatus")
    @Operation(summary = "Kafka 연결 상태 조회", description = "Kafka 브로커와의 연결 여부를 확인합니다. (반환값: CONNECTED / DISCONNECTED)")
    public String getKafkaStatus() {
        return kafkaService.isKafkaAvailable() ? "CONNECTED" : "DISCONNECTED";
    }
}
