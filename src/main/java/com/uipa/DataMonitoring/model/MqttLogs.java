package com.uipa.DataMonitoring.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tb_mqtt_logs", indexes = {
        @Index(name = "idx_ship_id", columnList = "shipId") // ship_id 기반 검색 최적화
})
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MqttLogs {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_index")
    private Long logIndex;

    // ShipInfo의 ID와 규격(length)을 맞춰주는 것이 좋음
    @Column(name = "ship_id", length = 50, nullable = false)
    private String shipId;

    // 각 로그의 발생 시간
    @Column(name = "log_timestamp", nullable = false)
    private LocalDateTime logTimestamp;

    // 수신 여부 (0 또는 1) - DB에는 NULL이 들어가지 않도록 강제
    @Column(name = "realdata", nullable = false)
    private Integer realdata;

    // 수신 여부 (0 또는 1)
    @Column(name = "loggerdata", nullable = false)
    private Integer loggerdata;
}