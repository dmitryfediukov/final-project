package ru.practicum.ewm.main.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import ru.practicum.stats.client.StatsClient;

@Configuration
public class StatsClientConfig {
    @Bean
    @Profile("!test")
    public StatsClient statsClient(DiscoveryClient discoveryClient,
                                   @Value("${ewm.stats-server.service-id}") String serviceId) {
        return new StatsClient(discoveryClient, serviceId);
    }

    @Bean
    @Profile("test")
    public StatsClient fixedStatsClient(@Value("${ewm.stats-server.url}") String url) {
        return new StatsClient(url);
    }
}
