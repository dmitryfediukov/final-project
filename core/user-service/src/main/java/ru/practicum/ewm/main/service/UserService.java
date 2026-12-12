package ru.practicum.ewm.main.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.main.dto.Dtos.*;
import ru.practicum.ewm.main.model.*;
import ru.practicum.ewm.main.repository.*;
import ru.practicum.ewm.main.client.CommentsClient;
import ru.practicum.ewm.main.client.EventsClient;
import ru.practicum.ewm.main.client.RequestsClient;
import ru.practicum.ewm.main.exception.ApiException;

@Service
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository users;
    private final EventsClient events;
    private final RequestsClient requests;
    private final CommentsClient comments;

    public UserService(UserRepository users, EventsClient events, RequestsClient requests, CommentsClient comments) {
        this.users = users;
        this.events = events;
        this.requests = requests;
        this.comments = comments;
    }

    public UserShortDto getUser(long id) {
        UserEntity user = findUser(id);
        return new UserShortDto(user.getId(), user.getName());
    }

    public List<UserDto> getUsers(List<Long> ids, int from, int size) {
        List<UserEntity> all = ids == null || ids.isEmpty() ? users.findAll() : users.findAllById(ids);
        return Pagination.slice(all, from, size).stream().map(this::userDto).toList();
    }

    @Transactional
    public UserDto createUser(UserRequest request) {
        return userDto(users.save(new UserEntity(request.name(), request.email())));
    }

    @Transactional
    public void deleteUser(long id) {
        UserEntity user = findUser(id);
        if (events.hasInitiatedEvents(id) || requests.hasRequests(id) || comments.hasComments(id)) {
            throw ApiException.conflict("User is referenced by events, requests or comments");
        }
        users.delete(user);
    }

    private UserEntity findUser(long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User with id=" + id + " was not found"));
    }

    private UserDto userDto(UserEntity user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail());
    }
}
