package com.uipa.DataMonitoring.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShipHistoryResponseDto {
    @Schema(description = "선박 ID")
    private String shipId;

    @Schema(description = "로그 발생 시각")
    private LocalDateTime logTimestamp;

    @Schema(description = "RealData 수신 여부 (0 or 1)")
    private int realdata;

    @Schema(description = "LoggerData 수신 여부 (0 or 1)")
    private int loggerdata;
}