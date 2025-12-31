package com.uipa.DataMonitoring.service;

import com.uipa.DataMonitoring.dto.ShipFullStatusDto;
import com.uipa.DataMonitoring.model.ShipInfo;
import com.uipa.DataMonitoring.mqtt.MqttService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShipDashboardService {

    private final ShipInfoService shipInfoService;
    private final MqttService mqttService;

    public List<ShipFullStatusDto> getDashboardStatus() {
        // 1. 모든 선박 가져오기
        List<ShipInfo> lstAllShips = shipInfoService.getAllShips();

        // 2. DTO 변환 후 리스트 반환 (가독성이 좋아짐)
        return lstAllShips.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    // ShipInfo 객체를 ShipFullStatusDto로 변환하는 메서드
    private ShipFullStatusDto convertToDto(ShipInfo info) {
        String strShipId = info.getShipId();

        // 로그 카운트 조회
        int nRealCount = mqttService.getLogRealDataCount(strShipId);
        int nLoggerCount = mqttService.getLogLoggerDataCount(strShipId);

        // 연결 상태 판단
        boolean bIsConnected = isShipConnected(info.getLastActiveTime());

        return ShipFullStatusDto.builder()
                .shipId(strShipId)
                .shipName(info.getShipName())
                .shipImo(info.getShipImo())
                .lastActiveTime(info.getLastActiveTime())
                .todayRealCount(nRealCount)
                .todayLoggerCount(nLoggerCount)
                .isConnected(bIsConnected)
                .build();
    }

    // 최근 접속 시간을 기준으로 연결 여부 판단 (10분 이내)
    private boolean isShipConnected(LocalDateTime dtLastActiveTime) {
        if (dtLastActiveTime == null) {
            return false;
        }

        long ldiffMinutes = ChronoUnit.MINUTES.between(dtLastActiveTime, LocalDateTime.now(ZoneId.of("UTC")));

        return ldiffMinutes <= 10;
    }
}