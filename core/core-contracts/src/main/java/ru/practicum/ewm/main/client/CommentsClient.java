package ru.practicum.ewm.main.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "comment-service")
public interface CommentsClient {
    @GetMapping("/internal/comments/authors/{id}/exists")
    boolean hasComments(@PathVariable("id") long id);
}
