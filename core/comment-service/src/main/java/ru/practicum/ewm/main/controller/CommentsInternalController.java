package ru.practicum.ewm.main.controller;

import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.main.client.CommentsClient;
import ru.practicum.ewm.main.repository.CommentRepository;

@RestController
public class CommentsInternalController implements CommentsClient {
    private final CommentRepository comments;

    public CommentsInternalController(CommentRepository comments) {
        this.comments = comments;
    }

    @Override
    public boolean hasComments(long id) {
        return comments.existsByAuthorId(id);
    }
}
