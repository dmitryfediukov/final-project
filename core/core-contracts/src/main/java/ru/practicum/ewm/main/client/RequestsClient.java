package ru.practicum.ewm.main.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "request-service")
public interface RequestsClient {
    @PostMapping("/internal/requests/confirmed-counts")
    java.util.Map<Long, Long> confirmedCounts(@RequestBody java.util.List<Long> eventIds);

    @GetMapping("/internal/requests/requesters/{id}/exists")
    boolean hasRequests(@PathVariable("id") long id);

    @GetMapping("/internal/requests/events/{eventId}/participants/{userId}/confirmed")
    boolean hasConfirmedRequest(@PathVariable("userId") long userId, @PathVariable("eventId") long eventId);
}
