package ru.practicum.ewm.main.controller;

import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import ru.practicum.ewm.main.client.RequestsClient;
import ru.practicum.ewm.main.model.RequestStatus;
import ru.practicum.ewm.main.repository.ParticipationRequestRepository;
import ru.practicum.ewm.main.repository.ParticipationRequestRepository.EventCount;

@RestController
public class RequestsInternalController implements RequestsClient {
    private final ParticipationRequestRepository requests;

    public RequestsInternalController(ParticipationRequestRepository requests) {
        this.requests = requests;
    }

    @Override
    public Map<Long, Long> confirmedCounts(List<Long> eventIds) {
        if (eventIds.isEmpty()) {
            return Map.of();
        }
        return requests.countByEventIds(eventIds, RequestStatus.CONFIRMED).stream()
                .collect(Collectors.toMap(EventCount::getEventId, EventCount::getTotal));
    }

    @Override
    public boolean hasRequests(long id) {
        return requests.existsByRequesterId(id);
    }

    @Override
    public boolean hasConfirmedRequest(long userId, long eventId) {
        return requests.existsByEventIdAndRequesterIdAndStatus(eventId, userId, RequestStatus.CONFIRMED);
    }
}
