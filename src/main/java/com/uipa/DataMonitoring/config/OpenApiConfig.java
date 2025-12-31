package com.uipa.DataMonitoring.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI apiInfo() {
        return new OpenAPI()
                .info(new Info()
                        .title("Ship Monitoring API")
                        .description("MQTT 기반 선박 데이터 모니터링 API 문서")
                        .version("1.0.0"));
    }
}
