package ru.practicum.ewm.main.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "event-service")
public interface EventsClient {
    @GetMapping("/internal/events/{id}")
    EventInfo event(@PathVariable("id") long id);

    @GetMapping("/internal/events/initiators/{id}/exists")
    boolean hasInitiatedEvents(@PathVariable("id") long id);

    record EventInfo(long initiatorId, String state, int participantLimit, boolean requestModeration) { }
}
