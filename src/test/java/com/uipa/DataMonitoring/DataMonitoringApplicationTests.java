package com.uipa.DataMonitoring;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestMqttConfig.class)
class DataMonitoringApplicationTests {
    @Test
    void contextLoads() {
    }
}

