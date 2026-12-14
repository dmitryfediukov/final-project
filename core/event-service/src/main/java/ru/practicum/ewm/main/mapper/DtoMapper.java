package ru.practicum.ewm.main.mapper;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.main.dto.Dtos.*;
import ru.practicum.ewm.main.model.*;
import ru.practicum.ewm.main.service.ParticipationCounts;
import ru.practicum.ewm.main.service.EventStatisticsService;

@Component
public class DtoMapper {
    private final ParticipationCounts requests;
    private final EventStatisticsService statistics;

    public DtoMapper(ParticipationCounts requests, EventStatisticsService statistics) {
        this.requests = requests;
        this.statistics = statistics;
    }

    public CategoryDto categoryDto(CategoryEntity e) {
        return new CategoryDto(e.getId(), e.getName());
    }

    public EventShortDto shortDto(EventEntity e, long confirmed, long views) {
        return new EventShortDto(e.getAnnotation(), categoryDto(e.getCategory()),
                confirmed, e.getEventDate(), e.getId(),
                new UserShortDto(e.getInitiatorId(), e.getInitiatorName()), e.isPaid(), e.getTitle(), views);
    }

    public EventFullDto fullDto(EventEntity e) {
        return fullDtos(List.of(e)).getFirst();
    }

    public List<EventFullDto> fullDtos(List<EventEntity> events) {
        Map<Long, Long> counts = requests.forEvents(events);
        Map<Long, Long> views = statistics.views(events);
        return events.stream()
                .map(event -> fullDto(event, counts.getOrDefault(event.getId(), 0L), views.getOrDefault(event.getId(), 0L)))
                .toList();
    }

    private EventFullDto fullDto(EventEntity e, long confirmed, long views) {
        return new EventFullDto(e.getAnnotation(), categoryDto(e.getCategory()),
                confirmed, e.getCreatedOn(),
                e.getDescription(), e.getEventDate(), e.getId(), new UserShortDto(e.getInitiatorId(), e.getInitiatorName()),
                new Location(e.getLat(), e.getLon()), e.getPublishedOn(), e.isPaid(), e.getParticipantLimit(),
                e.isRequestModeration(), e.getState().name(), e.getTitle(),
                views);
    }

    public CompilationDto compilationDto(CompilationEntity e) {
        return new CompilationDto(shortDtos(e.getEvents()), e.getId(), e.isPinned(), e.getTitle());
    }

    public List<EventShortDto> shortDtos(List<EventEntity> list) {
        Map<Long, Long> viewCounts = statistics.views(list);
        Map<Long, Long> counts = requests.forEvents(list);
        return list.stream().map(e -> shortDto(e, counts.getOrDefault(e.getId(), 0L),
                viewCounts.getOrDefault(e.getId(), 0L))).toList();
    }
}
