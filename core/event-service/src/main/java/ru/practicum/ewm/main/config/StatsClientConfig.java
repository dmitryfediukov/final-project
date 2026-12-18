package ru.practicum.ewm.main.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import ru.practicum.stats.client.RecommendationsClient;
import ru.practicum.stats.client.UserActionsClient;

@Configuration
@Profile("!test")
@Import({RecommendationsClient.class, UserActionsClient.class})
public class StatsClientConfig {
}
