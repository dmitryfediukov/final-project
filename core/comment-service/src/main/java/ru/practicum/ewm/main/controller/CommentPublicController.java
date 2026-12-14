package ru.practicum.ewm.main.controller;

import java.util.List;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.practicum.ewm.main.dto.Dtos.*;
import ru.practicum.ewm.main.service.CommentService;

@RestController
@Validated
public class CommentPublicController {
    private final CommentService commentService;

    public CommentPublicController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping("/events/{eventId}/comments")
    public List<CommentDto> eventComments(@PathVariable long eventId,
            @RequestParam(defaultValue = "0") @PositiveOrZero int from,
            @RequestParam(defaultValue = "10") @Positive int size) {
        return commentService.getPublishedComments(eventId, from, size);
    }

    @GetMapping("/comments/{commentId}")
    public CommentDto comment(@PathVariable long commentId) {
        return commentService.getPublishedComment(commentId);
    }
}
