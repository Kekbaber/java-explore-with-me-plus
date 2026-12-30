package ru.practicum.stat.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
public class StatClientAutoConfiguration {

    @Bean
    public StatClient statClient(DiscoveryClient discoveryClient,
                                 @Value("${stat.service.id:stats-server}") String statsServiceId,
                                 @Value("${stat.app.name:ewm-main-service}") String appName) {
        return new StatClient(discoveryClient, statsServiceId, appName);
    }
}
