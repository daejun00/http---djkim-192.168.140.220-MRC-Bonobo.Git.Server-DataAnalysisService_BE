package com.uipa.DataMonitoring.mqtt;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MqttLineLog {

    private String logTimeStamp;

    private int realdata;

    private int loggerdata;
}