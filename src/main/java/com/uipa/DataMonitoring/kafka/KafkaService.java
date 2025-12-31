package com.uipa.DataMonitoring.kafka;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Properties;

@Service
public class KafkaService {

    private final AdminClient adminClient;

    public KafkaService(@Value("${spring.kafka.bootstrap-servers}") String strBootstrapServers) {
        Properties props = new Properties();
        props.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, strBootstrapServers);

        this.adminClient = AdminClient.create(props);
    }

    public boolean isKafkaAvailable() {
        try {
            adminClient.describeCluster().clusterId().get();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
