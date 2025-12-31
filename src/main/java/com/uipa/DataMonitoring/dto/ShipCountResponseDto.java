package com.uipa.DataMonitoring.dto;

import com.uipa.DataMonitoring.mqtt.MqttLineLog;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShipCountResponseDto {

    @Schema(description = "선박 ID (호출부호)")
    private String shipId;

    // @Schema(description = "가장 최근 로그 타임스탬프")
    // private String logTimestamp;

    @Schema(description = "RealData 수신 카운트")
    private int realdata;

    @Schema(description = "LoggerData 수신 카운트")
    private int loggerdata;

    @Schema(description = "로그 상세 기록")
    private List<MqttLineLog> logs;
}