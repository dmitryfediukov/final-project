package ru.practicum.ewm.main.service;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.main.dto.Dtos.*;
import ru.practicum.ewm.main.exception.ApiException;
import ru.practicum.ewm.main.client.EventsClient;
import ru.practicum.ewm.main.client.EventsClient.EventInfo;
import ru.practicum.ewm.main.client.UsersClient;
import ru.practicum.ewm.main.model.*;
import ru.practicum.ewm.main.repository.CommentRepository;
import ru.practicum.ewm.main.repository.OffsetPageRequest;

@Service
@Transactional(readOnly = true)
public class CommentService {
    private final CommentRepository comments;
    private final UsersClient usersClient;
    private final EventsClient eventsClient;

    public CommentService(CommentRepository comments, UsersClient usersClient, EventsClient eventsClient) {
        this.comments = comments;
        this.usersClient = usersClient;
        this.eventsClient = eventsClient;
    }

    @Transactional
    public CommentDto createComment(long userId, CommentRequest request) {
        UserShortDto author = usersClient.user(userId);
        EventInfo event = eventsClient.event(request.eventId());
        if (!"PUBLISHED".equals(event.state()))
            throw ApiException.conflict("Event is not published");
        CommentEntity comment = new CommentEntity();
        comment.setText(request.text());
        comment.setCreated(LocalDateTime.now());
        comment.setAuthorId(author.id());
        comment.setAuthorName(author.name());
        comment.setEventId(request.eventId());
        comment.setStatus(CommentStatus.PENDING);
        return commentDto(comments.save(comment));
    }

    public List<CommentDto> getUserComments(long userId, int from, int size) {
        usersClient.user(userId);
        return comments.findAll((root, query, cb) -> cb.equal(root.get("authorId"), userId),
                new OffsetPageRequest(from, size, Sort.by("created").descending())).getContent().stream()
                .map(this::commentDto).toList();
    }

    @Transactional
    public CommentDto updateComment(long userId, long commentId, CommentUpdate update) {
        CommentEntity comment = ownComment(userId, commentId);
        comment.setText(update.text());
        comment.setStatus(CommentStatus.PENDING);
        comment.setPublishedOn(null);
        return commentDto(comment);
    }

    @Transactional
    public void deleteComment(long userId, long commentId) {
        comments.delete(ownComment(userId, commentId));
    }

    public List<CommentDto> getPublishedComments(long eventId, int from, int size) {
        EventInfo event = eventsClient.event(eventId);
        if (!"PUBLISHED".equals(event.state()))
            throw ApiException.notFound("Published event was not found");
        Specification<CommentEntity> spec = (root, query, cb) -> cb.and(cb.equal(root.get("eventId"), eventId),
                cb.equal(root.get("status"), CommentStatus.PUBLISHED));
        return comments.findAll(spec, new OffsetPageRequest(from, size, Sort.by("created").descending())).getContent()
                .stream().map(this::commentDto).toList();
    }

    public CommentDto getPublishedComment(long commentId) {
        CommentEntity comment = comment(commentId);
        if (comment.getStatus() != CommentStatus.PUBLISHED || !"PUBLISHED".equals(eventsClient.event(comment.getEventId()).state()))
            throw ApiException.notFound("Published comment was not found");
        return commentDto(comment);
    }

    public List<CommentDto> searchComments(List<Long> users, List<Long> events, List<String> states,
            LocalDateTime rangeStart, LocalDateTime rangeEnd, int from, int size) {
        if (rangeStart != null && rangeEnd != null && rangeStart.isAfter(rangeEnd))
            throw ApiException.badRequest("rangeStart must not be after rangeEnd");
        Specification<CommentEntity> spec = (root, query, cb) -> cb.conjunction();
        if (users != null && !users.isEmpty())
            spec = spec.and((root, query, cb) -> root.get("authorId").in(users));
        if (events != null && !events.isEmpty())
            spec = spec.and((root, query, cb) -> root.get("eventId").in(events));
        if (states != null && !states.isEmpty()) {
            List<CommentStatus> parsed = states.stream().map(this::commentStatus).toList();
            spec = spec.and((root, query, cb) -> root.get("status").in(parsed));
        }
        if (rangeStart != null)
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("created"), rangeStart));
        if (rangeEnd != null)
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("created"), rangeEnd));
        return comments.findAll(spec, new OffsetPageRequest(from, size, Sort.by("created").descending())).getContent()
                .stream().map(this::commentDto).toList();
    }

    @Transactional
    public CommentDto moderateComment(long commentId, CommentModeration moderation) {
        CommentEntity comment = comment(commentId);
        CommentStatus status = commentStatus(moderation.status());
        if (status != CommentStatus.PUBLISHED && status != CommentStatus.REJECTED)
            throw ApiException.badRequest("Status must be PUBLISHED or REJECTED");
        if (comment.getStatus() == status)
            throw ApiException.conflict("Comment already has status " + status.name());
        comment.setStatus(status);
        comment.setPublishedOn(status == CommentStatus.PUBLISHED ? LocalDateTime.now() : null);
        return commentDto(comment);
    }

    @Transactional
    public void deleteCommentByAdmin(long commentId) {
        comments.delete(comment(commentId));
    }

    private CommentEntity ownComment(long userId, long commentId) {
        usersClient.user(userId);
        CommentEntity comment = comment(commentId);
        if (!comment.getAuthorId().equals(userId))
            throw ApiException.notFound("Comment does not belong to user");
        return comment;
    }

    private CommentStatus commentStatus(String value) {
        try {
            return CommentStatus.valueOf(value);
        } catch (RuntimeException e) {
            throw ApiException.badRequest("Unknown comment status: " + value);
        }
    }

    private CommentEntity comment(long id) {
        return comments.findById(id)
                .orElseThrow(() -> ApiException.notFound("Comment with id=" + id + " was not found"));
    }

    private CommentDto commentDto(CommentEntity comment) {
        return new CommentDto(comment.getId(), comment.getText(), comment.getEventId(),
                new UserShortDto(comment.getAuthorId(), comment.getAuthorName()), comment.getStatus().name(),
                comment.getCreated(), comment.getPublishedOn());
    }
}
