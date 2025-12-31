package com.uipa.DataMonitoring.controller;

import com.uipa.DataMonitoring.mqtt.MqttService;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
// @RequestMapping("/api")
@RequiredArgsConstructor
public class MqttStatusController {

    private final MqttService mqttService;

    @GetMapping("/api/mqttStatus")
    @Operation(summary = "MQTT 연결 상태 조회", description = "MQTT 브로커와의 연결 여부를 확인합니다. (반환값: CONNECTED / DISCONNECTED)")
    public String status() {
        return mqttService.isConnected() ? "CONNECTED" : "DISCONNECTED";
    }
}
