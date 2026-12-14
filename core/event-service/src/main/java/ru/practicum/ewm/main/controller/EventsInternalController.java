package ru.practicum.ewm.main.controller;

import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.main.client.EventsClient;
import ru.practicum.ewm.main.model.EventEntity;
import ru.practicum.ewm.main.repository.EventRepository;
import ru.practicum.ewm.main.exception.ApiException;

@RestController
public class EventsInternalController implements EventsClient {
    private final EventRepository events;

    public EventsInternalController(EventRepository events) {
        this.events = events;
    }

    @Override
    public EventInfo event(long id) {
        EventEntity event = events.findById(id)
                .orElseThrow(() -> ApiException.notFound("Event with id=" + id + " was not found"));
        return new EventInfo(event.getInitiatorId(), event.getState().name(), event.getParticipantLimit(),
                event.isRequestModeration());
    }

    @Override
    public boolean hasInitiatedEvents(long id) {
        return events.existsByInitiatorId(id);
    }
}
