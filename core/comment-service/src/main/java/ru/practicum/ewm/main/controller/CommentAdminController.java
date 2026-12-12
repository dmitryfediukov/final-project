package ru.practicum.ewm.main.controller;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.validation.annotation.Validated;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.practicum.ewm.main.dto.Dtos.*;
import ru.practicum.ewm.main.service.CommentService;

@RestController
@Validated
@RequestMapping("/admin")
public class CommentAdminController {
    private static final String DATE_PATTERN = "yyyy-MM-dd HH:mm:ss";
    private final CommentService commentService;

    public CommentAdminController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping("/comments")
    public List<CommentDto> comments(@RequestParam(required = false) List<Long> users,
            @RequestParam(required = false) List<Long> events, @RequestParam(required = false) List<String> states,
            @RequestParam(required = false) @DateTimeFormat(pattern = DATE_PATTERN) LocalDateTime rangeStart,
            @RequestParam(required = false) @DateTimeFormat(pattern = DATE_PATTERN) LocalDateTime rangeEnd,
            @RequestParam(defaultValue = "0") @PositiveOrZero int from,
            @RequestParam(defaultValue = "10") @Positive int size) {
        return commentService.searchComments(users, events, states, rangeStart, rangeEnd, from, size);
    }

    @PatchMapping("/comments/{commentId}")
    public CommentDto moderateComment(@PathVariable long commentId, @Valid @RequestBody CommentModeration moderation) {
        return commentService.moderateComment(commentId, moderation);
    }

    @DeleteMapping("/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@PathVariable long commentId) {
        commentService.deleteCommentByAdmin(commentId);
    }
}
