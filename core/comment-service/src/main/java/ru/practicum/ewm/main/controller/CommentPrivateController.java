package ru.practicum.ewm.main.controller;

import jakarta.validation.Valid;
import java.util.List;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.practicum.ewm.main.dto.Dtos.*;
import ru.practicum.ewm.main.service.CommentService;

@RestController
@Validated
@RequestMapping("/users/{userId}")
public class CommentPrivateController {
    private final CommentService commentService;

    public CommentPrivateController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping("/comments")
    public List<CommentDto> comments(@PathVariable long userId,
            @RequestParam(defaultValue = "0") @PositiveOrZero int from,
            @RequestParam(defaultValue = "10") @Positive int size) {
        return commentService.getUserComments(userId, from, size);
    }

    @PostMapping("/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentDto createComment(@PathVariable long userId, @Valid @RequestBody CommentRequest request) {
        return commentService.createComment(userId, request);
    }

    @PatchMapping("/comments/{commentId}")
    public CommentDto updateComment(@PathVariable long userId, @PathVariable long commentId,
            @Valid @RequestBody CommentUpdate update) {
        return commentService.updateComment(userId, commentId, update);
    }

    @DeleteMapping("/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@PathVariable long userId, @PathVariable long commentId) {
        commentService.deleteComment(userId, commentId);
    }
}
