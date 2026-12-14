package ru.practicum.ewm.main.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.practicum.ewm.main.dto.Dtos.*;
import ru.practicum.ewm.main.service.RequestService;

@RestController
@Validated
@RequestMapping("/users/{userId}")
public class RequestController {
    private final RequestService requestService;

    public RequestController(RequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping("/events/{eventId}/requests")
    public List<RequestDto> eventRequests(@PathVariable long userId, @PathVariable long eventId) {
        return requestService.getRequestsByEvent(userId, eventId);
    }

    @PatchMapping("/events/{eventId}/requests")
    public RequestStatusResult updateRequests(@PathVariable long userId, @PathVariable long eventId,
            @Valid @RequestBody RequestStatusUpdate update) {
        return requestService.updateRequests(userId, eventId, update);
    }

    @GetMapping("/requests")
    public List<RequestDto> requests(@PathVariable long userId) {
        return requestService.getRequestsByRequester(userId);
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public RequestDto createRequest(@PathVariable long userId, @RequestParam long eventId) {
        return requestService.createRequest(userId, eventId);
    }

    @PatchMapping("/requests/{requestId}/cancel")
    public RequestDto cancelRequest(@PathVariable long userId, @PathVariable long requestId) {
        return requestService.cancelRequest(userId, requestId);
    }
}
