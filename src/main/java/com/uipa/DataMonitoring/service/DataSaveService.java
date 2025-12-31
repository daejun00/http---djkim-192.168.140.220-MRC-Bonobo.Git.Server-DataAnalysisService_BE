package com.uipa.DataMonitoring.service;

import com.uipa.DataMonitoring.model.MqttLogs;
import com.uipa.DataMonitoring.mqtt.MqttLineLog;
import com.uipa.DataMonitoring.repository.MqttLogsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DataSaveService {

    private final MqttLogsRepository mqttLogsRepository;

    @Transactional
    public void saveMqttLogs(Map<String, List<MqttLineLog>> mapAllLogEntries) {
        System.out.println("DB 저장 시작: " + LocalDateTime.now());

        List<MqttLogs> lstEntitiesToSave = new ArrayList<>();

        // 타임스탬프 파싱 포맷 (예: 2025-12-17T00:09:04:)
        DateTimeFormatter dtFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

        // 맵을 순회하며 엔티티 생성
        mapAllLogEntries.forEach((shipId, logs) -> {
            // A00로 시작하거나 shipId가 CYBERTEST2인 테스트 선박은 저장에서 제외
            if (shipId != null && (shipId.startsWith("A00") || shipId.equals("CYBERTEST2"))) {
                // 다음 선박으로 넘어감
                return;
            }

            for (MqttLineLog log : logs) {
                try {
                    String strRawTs = log.getLogTimeStamp();
                    // 안전한 파싱을 위해 콜론 제거
                    String strCleanTs = strRawTs.endsWith(":") ? strRawTs.substring(0, strRawTs.length() - 1)
                            : strRawTs;

                    // 로그 파일이 UTC라면 여기서 파싱된 값도 UTC 기준
                    LocalDateTime dtUtcTime = LocalDateTime.parse(strCleanTs, dtFormatter);

                    lstEntitiesToSave.add(MqttLogs.builder()
                            .shipId(shipId)
                            .logTimestamp(dtUtcTime)
                            .realdata(log.getRealdata())
                            .loggerdata(log.getLoggerdata())
                            .build());
                } catch (Exception e) {
                    System.err.println("시간 파싱 실패 [" + shipId + "]: " + log.getLogTimeStamp());
                }
            }
        });

        // DB 일괄 저장
        if (!lstEntitiesToSave.isEmpty()) {
            mqttLogsRepository.saveAll(lstEntitiesToSave);
            System.out.println("총 " + lstEntitiesToSave.size() + "건의 상세 로그가 tb_mqtt_logs에 저장되었습니다.");
        } else {
            System.out.println("저장할 데이터가 없습니다.");
        }
    }
}