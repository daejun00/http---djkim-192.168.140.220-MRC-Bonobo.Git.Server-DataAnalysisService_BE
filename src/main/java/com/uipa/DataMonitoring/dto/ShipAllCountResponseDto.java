package com.uipa.DataMonitoring.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
@AllArgsConstructor
public class ShipAllCountResponseDto {
    private Map<String, Integer> realdata;
    private Map<String, Integer> loggerdata;
}
