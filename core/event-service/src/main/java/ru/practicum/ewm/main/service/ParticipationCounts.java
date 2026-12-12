package ru.practicum.ewm.main.service;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.practicum.ewm.main.client.RequestsClient;
import ru.practicum.ewm.main.model.EventEntity;

@Service
public class ParticipationCounts {
    private static final String POLICY = "requestCounts";
    private static final Logger LOG = LoggerFactory.getLogger(ParticipationCounts.class);

    private final RequestsClient requests;
    private final CircuitBreakerRegistry breakers;
    private final RetryRegistry retries;

    public ParticipationCounts(RequestsClient requests, CircuitBreakerRegistry breakers, RetryRegistry retries) {
        this.requests = requests;
        this.breakers = breakers;
        this.retries = retries;
    }

    public Map<Long, Long> forEvents(List<EventEntity> events) {
        if (events.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = events.stream().map(EventEntity::getId).distinct().toList();
        Supplier<Map<Long, Long>> load = () -> requests.confirmedCounts(ids);
        try {
            return breakers.circuitBreaker(POLICY).executeSupplier(() -> retries.retry(POLICY).executeSupplier(load));
        } catch (feign.FeignException | io.github.resilience4j.circuitbreaker.CallNotPermittedException e) {
            LOG.debug("Participation counts unavailable", e);
            return Map.of();
        }
    }
}
