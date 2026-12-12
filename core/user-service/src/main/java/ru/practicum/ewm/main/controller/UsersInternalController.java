package ru.practicum.ewm.main.controller;

import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.main.client.UsersClient;
import ru.practicum.ewm.main.dto.Dtos.UserShortDto;
import ru.practicum.ewm.main.service.UserService;

@RestController
public class UsersInternalController implements UsersClient {
    private final UserService users;

    public UsersInternalController(UserService users) {
        this.users = users;
    }

    @Override
    public UserShortDto user(long id) {
        return users.getUser(id);
    }
}
