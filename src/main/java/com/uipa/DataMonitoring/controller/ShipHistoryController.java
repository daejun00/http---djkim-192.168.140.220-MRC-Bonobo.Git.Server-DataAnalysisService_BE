package com.uipa.DataMonitoring.controller;

import com.uipa.DataMonitoring.dto.ShipHistoryResponseDto;
import com.uipa.DataMonitoring.model.MqttLogs;
import com.uipa.DataMonitoring.repository.MqttLogsRepository;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/history")
@RequiredArgsConstructor
public class ShipHistoryController {

    private final MqttLogsRepository repository;

    @GetMapping("/logHistory")
    @Operation(summary = "DB 전체 로그 조회", description = "저장된 모든 시간별 로그를 DTO 형식으로 반환합니다.")
    public List<ShipHistoryResponseDto> getAllHistory() {
        return repository.findAll().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @GetMapping("/{shipId}")
    @Operation(summary = "특정 선박 DB 로그 조회", description = "특정 shipId의 모든 이력을 DTO 형식으로 반환합니다.")
    public List<ShipHistoryResponseDto> getShipHistory(@PathVariable(name = "shipId") String strShipId) {
        return repository.findByShipId(
                strShipId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    // Entity -> DTO 변환 메서드
    private ShipHistoryResponseDto convertToDto(MqttLogs entity) {
        return ShipHistoryResponseDto.builder()
                .shipId(entity.getShipId())
                .logTimestamp(entity.getLogTimestamp())
                .realdata(entity.getRealdata())
                .loggerdata(entity.getLoggerdata())
                .build();
    }
}