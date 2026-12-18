package ru.practicum.ewm.main.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.main.dto.Dtos.*;
import ru.practicum.ewm.main.exception.ApiException;
import ru.practicum.ewm.main.model.*;
import ru.practicum.ewm.main.repository.*;
import ru.practicum.ewm.main.client.EventsClient;
import ru.practicum.ewm.main.client.EventsClient.EventInfo;
import ru.practicum.ewm.main.client.UsersClient;

@Service
@Transactional(readOnly = true)
public class RequestService {
    private final ParticipationRequestRepository requests;
    private final UsersClient users;
    private final EventsClient events;
    private final RegistrationOutboxRepository outbox;

    public RequestService(ParticipationRequestRepository requests, UsersClient users, EventsClient events,
                          RegistrationOutboxRepository outbox) {
        this.requests = requests;
        this.users = users;
        this.events = events;
        this.outbox = outbox;
    }

    @Transactional
    public RequestDto createRequest(long requesterId, long eventId) {
        users.user(requesterId);
        EventInfo event = events.event(eventId);
        if (event.initiatorId() == requesterId)
            throw ApiException.conflict("Initiator cannot request own event");
        if (!"PUBLISHED".equals(event.state()))
            throw ApiException.conflict("Event is not published");
        if (requests.existsByEventIdAndRequesterId(eventId, requesterId))
            throw ApiException.conflict("Request already exists");
        long confirmed = requests.countByEventIdAndStatus(eventId, RequestStatus.CONFIRMED);
        if (event.participantLimit() > 0 && confirmed >= event.participantLimit())
            throw ApiException.conflict("Participant limit is reached");
        ParticipationRequestEntity request = new ParticipationRequestEntity();
        request.setCreated(LocalDateTime.now());
        request.setEventId(eventId);
        request.setRequesterId(requesterId);
        request.setStatus(!event.requestModeration() || event.participantLimit() == 0 ? RequestStatus.CONFIRMED
                : RequestStatus.PENDING);
        ParticipationRequestEntity saved = requests.save(request);
        outbox.save(new RegistrationAction(requesterId, eventId, java.time.Instant.now()));
        return requestDto(saved);
    }

    public List<RequestDto> getRequestsByRequester(long requesterId) {
        users.user(requesterId);
        return requests.findByRequesterIdOrderByCreatedAsc(requesterId).stream().map(this::requestDto).toList();
    }

    public List<RequestDto> getRequestsByEvent(long userId, long eventId) {
        ownedEvent(userId, eventId);
        return requests.findByEventIdOrderByCreatedAsc(eventId).stream().map(this::requestDto).toList();
    }

    @Transactional
    public RequestDto cancelRequest(long userId, long requestId) {
        ParticipationRequestEntity request = request(requestId);
        if (!request.getRequesterId().equals(userId))
            throw ApiException.notFound("Request does not belong to user");
        request.setStatus(RequestStatus.CANCELED);
        return requestDto(request);
    }

    @Transactional
    public RequestStatusResult updateRequests(long userId, long eventId, RequestStatusUpdate update) {
        EventInfo event = ownedEvent(userId, eventId);
        if (!"CONFIRMED".equals(update.status()) && !"REJECTED".equals(update.status()))
            throw ApiException.badRequest("Status must be CONFIRMED or REJECTED");
        List<RequestDto> confirmed = new ArrayList<>();
        List<RequestDto> rejected = new ArrayList<>();
        long alreadyConfirmed = requests.countByEventIdAndStatus(eventId, RequestStatus.CONFIRMED);
        if ("CONFIRMED".equals(update.status()) && event.participantLimit() > 0
                && alreadyConfirmed >= event.participantLimit()) {
            throw ApiException.conflict("Participant limit is reached");
        }
        for (Long id : update.requestIds()) {
            ParticipationRequestEntity request = request(id);
            if (!request.getEventId().equals(eventId) || request.getStatus() != RequestStatus.PENDING)
                throw ApiException.conflict("Request is not pending for this event");
            if ("REJECTED".equals(update.status())) {
                request.setStatus(RequestStatus.REJECTED);
                rejected.add(requestDto(request));
            } else if (event.participantLimit() > 0 && alreadyConfirmed >= event.participantLimit()) {
                request.setStatus(RequestStatus.REJECTED);
                rejected.add(requestDto(request));
            } else {
                request.setStatus(RequestStatus.CONFIRMED);
                confirmed.add(requestDto(request));
                alreadyConfirmed++;
            }
        }
        return new RequestStatusResult(confirmed, rejected);
    }

    private EventInfo ownedEvent(long userId, long eventId) {
        EventInfo event = events.event(eventId);
        if (event.initiatorId() != userId) {
            throw ApiException.notFound("Event was not found for user");
        }
        return event;
    }

    private ParticipationRequestEntity request(long id) {
        return requests.findById(id)
                .orElseThrow(() -> ApiException.notFound("Request with id=" + id + " was not found"));
    }

    private RequestDto requestDto(ParticipationRequestEntity request) {
        return new RequestDto(request.getCreated(), request.getEventId(), request.getId(), request.getRequesterId(),
                request.getStatus().name());
    }
}
