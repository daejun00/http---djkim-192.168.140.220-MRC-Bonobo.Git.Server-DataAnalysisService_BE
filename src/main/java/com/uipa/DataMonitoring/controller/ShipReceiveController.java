package com.uipa.DataMonitoring.controller;

import com.uipa.DataMonitoring.dto.ShipAllCountResponseDto;
import com.uipa.DataMonitoring.dto.ShipCountResponseDto;
import com.uipa.DataMonitoring.dto.ShipFullStatusDto;
import com.uipa.DataMonitoring.mqtt.MqttService;
import com.uipa.DataMonitoring.service.ShipDashboardService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ship")
@RequiredArgsConstructor
public class ShipReceiveController {

    private final MqttService mqttService;
    private final ShipDashboardService shipDashboardService;

    @GetMapping("/count/{shipId}")
    @Operation(summary = "선박별 데이터 카운트 조회", description = "특정 선박의 RealData/LoggerData 개수를 조회합니다.")
    public ShipCountResponseDto getShipCount(
            @Parameter(description = "선박 ID", required = true) @PathVariable(name = "shipId") String shipId) {
        return ShipCountResponseDto.builder()
                .shipId(shipId)
                // .logTimestamp(mqttService.getLogTimestamp(shipId))
                .realdata(mqttService.getLogRealDataCount(shipId))
                .loggerdata(mqttService.getLogLoggerDataCount(shipId))
                .logs(mqttService.getLogEntries(shipId))
                .build();
    }

    @GetMapping("/count/all")
    @Operation(summary = "전체 선박 데이터 카운트 조회", description = "모든 선박의 RealData / LoggerData 데이터 수신 개수를 조회합니다.")
    public ShipAllCountResponseDto getAllCount() {
        return ShipAllCountResponseDto.builder()
                .realdata(mqttService.getRealDataAll())
                .loggerdata(mqttService.getLoggerDataAll())
                .build();
    }

    @GetMapping("/dashboard")
    @Operation(summary = "대시보드용 전체 선박 상태", description = "대시보드용 전체 선박 상태 조회")
    public List<ShipFullStatusDto> getDashboardStatus() {
        return shipDashboardService.getDashboardStatus();
    }
}
