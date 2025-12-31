package com.uipa.DataMonitoring.repository;

import com.uipa.DataMonitoring.model.ShipInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ShipInfoRepository extends JpaRepository<ShipInfo, String> {
}