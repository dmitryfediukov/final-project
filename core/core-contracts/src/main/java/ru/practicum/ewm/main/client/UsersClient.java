package ru.practicum.ewm.main.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "user-service")
public interface UsersClient {
    @GetMapping("/internal/users/{id}")
    ru.practicum.ewm.main.dto.Dtos.UserShortDto user(@PathVariable("id") long id);
}
