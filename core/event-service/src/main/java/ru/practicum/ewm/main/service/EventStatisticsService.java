package ru.practicum.ewm.main.service;

import io.grpc.StatusRuntimeException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.practicum.ewm.main.exception.ApiException;
import ru.practicum.ewm.main.model.EventEntity;
import ru.practicum.ewm.stats.proto.ActionTypeProto;
import ru.practicum.ewm.stats.proto.RecommendedEventProto;
import ru.practicum.stats.client.RecommendationsClient;
import ru.practicum.stats.client.UserActionsClient;

@Service
public class EventStatisticsService {
    private static final Logger LOG = LoggerFactory.getLogger(EventStatisticsService.class);

    private final RecommendationsClient recommendations;
    private final UserActionsClient actions;

    public EventStatisticsService(RecommendationsClient recommendations,
                                  UserActionsClient actions) {
        this.recommendations = recommendations;
        this.actions = actions;
    }

    public Map<Long, Double> ratings(Collection<EventEntity> events) {
        List<Long> ids = events.stream().map(EventEntity::getId).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        try {
            return recommendations.interactions(ids).stream().collect(
                    Collectors.toMap(RecommendedEventProto::getEventId, RecommendedEventProto::getScore));
        } catch (StatusRuntimeException e) {
            LOG.warn("Event ratings are temporarily unavailable", e);
            return Map.of();
        }
    }

    public List<RecommendedEventProto> recommend(long userId, int size) {
        try {
            return recommendations.recommend(userId, size);
        } catch (StatusRuntimeException e) {
            throw unavailable("Recommendations temporarily unavailable");
        }
    }

    public void view(long userId, long eventId) {
        try {
            actions.send(userId, eventId, ActionTypeProto.ACTION_VIEW);
        } catch (StatusRuntimeException e) {
            LOG.warn("View could not be recorded for event {}", eventId, e);
        }
    }

    public void send(long userId, long eventId, ActionTypeProto type) {
        try {
            actions.send(userId, eventId, type);
        } catch (StatusRuntimeException e) {
            throw unavailable("Could not record the like");
        }
    }

    private ApiException unavailable(String message) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Service temporarily unavailable.", message);
    }
}
