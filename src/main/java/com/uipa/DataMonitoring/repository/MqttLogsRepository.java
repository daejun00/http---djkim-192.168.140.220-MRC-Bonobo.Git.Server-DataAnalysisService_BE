package com.uipa.DataMonitoring.repository;

import com.uipa.DataMonitoring.model.MqttLogs;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MqttLogsRepository extends JpaRepository<MqttLogs, Long> {
    // ship_id 인덱스를 활용한 검색
    List<MqttLogs> findByShipId(String shipId);
}