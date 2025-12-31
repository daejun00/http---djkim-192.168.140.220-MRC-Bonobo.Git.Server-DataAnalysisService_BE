package com.uipa.DataMonitoring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DataMonitoringApplication {

	public static void main(String[] args) {
		SpringApplication.run(DataMonitoringApplication.class, args);
	}

}
