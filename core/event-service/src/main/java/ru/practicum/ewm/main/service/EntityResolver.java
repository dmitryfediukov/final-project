package ru.practicum.ewm.main.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.main.client.UsersClient;
import ru.practicum.ewm.main.exception.ApiException;
import ru.practicum.ewm.main.model.*;
import ru.practicum.ewm.main.repository.*;

@Component
@Transactional(readOnly = true)
public class EntityResolver {
    private final UsersClient users;
    private final CategoryRepository categories;
    private final EventRepository events;
    private final CompilationRepository compilations;

    public EntityResolver(UsersClient users, CategoryRepository categories, EventRepository events,
                          CompilationRepository compilations) {
        this.users = users;
        this.categories = categories;
        this.events = events;
        this.compilations = compilations;
    }

    public EventEntity getOwnedEvent(long userId, long eventId) {
        EventEntity event = event(eventId);
        if (!event.getInitiatorId().equals(userId))
            throw ApiException.notFound("Event was not found for user");
        return event;
    }

    public ru.practicum.ewm.main.dto.Dtos.UserShortDto user(long id) {
        return users.user(id);
    }

    public CategoryEntity category(long id) {
        return categories.findById(id)
                .orElseThrow(() -> ApiException.notFound("Category with id=" + id + " was not found"));
    }

    public EventEntity event(long id) {
        return events.findById(id).orElseThrow(() -> ApiException.notFound("Event with id=" + id + " was not found"));
    }

    public CompilationEntity compilation(long id) {
        return compilations.findById(id)
                .orElseThrow(() -> ApiException.notFound("Compilation with id=" + id + " was not found"));
    }

    public List<EventEntity> resolveEvents(List<Long> ids) {
        if (ids == null || ids.isEmpty())
            return new ArrayList<>();
        List<EventEntity> result = events.findAllById(ids);
        if (result.size() != ids.stream().distinct().count())
            throw ApiException.notFound("One or more events were not found");
        return result;
    }
}
