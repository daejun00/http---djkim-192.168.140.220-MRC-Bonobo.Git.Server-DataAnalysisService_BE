package com.uipa.DataMonitoring.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class ShipFullStatusDto {

    @Schema(description = "선박 ID (CallSign)")
    private String shipId;

    @Schema(description = "선박 이름 (DB 관리)")
    private String shipName;

    @Schema(description = "IMO 번호 (DB 관리)")
    private String shipImo;

    @Schema(description = "마지막 통신 시간 (UTC)")
    private LocalDateTime lastActiveTime;

    @Schema(description = "금일 RealData 수신 횟수 (메모리 캐시)")
    private int todayRealCount;

    @Schema(description = "금일 LoggerData 수신 횟수 (메모리 캐시)")
    private int todayLoggerCount;

    @Schema(description = "연결 상태 (최근 10분 내 통신 여부)")
    private boolean isConnected;
}