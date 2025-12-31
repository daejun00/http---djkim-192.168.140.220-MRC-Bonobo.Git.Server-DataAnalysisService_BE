package com.uipa.DataMonitoring;

import com.uipa.DataMonitoring.mqtt.MqttService;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.mockito.Mockito;

@TestConfiguration
public class TestMqttConfig {

    @Bean
    public MqttService mqttService() {
        MqttService mockService = Mockito.mock(MqttService.class);
        Mockito.when(mockService.isConnected()).thenReturn(true);
        return mockService;
    }
}
