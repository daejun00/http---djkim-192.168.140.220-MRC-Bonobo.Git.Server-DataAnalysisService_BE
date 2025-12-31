package com.uipa.DataMonitoring.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tb_ship_info")
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShipInfo {

    // CallSign
    @Id
    @Column(name = "ship_id", length = 50)
    private String shipId;

    @Column(name = "ship_name")
    private String shipName;

    @Column(name = "ship_imo")
    private String shipImo;

    @Column(name = "last_active_time")
    private LocalDateTime lastActiveTime;
}