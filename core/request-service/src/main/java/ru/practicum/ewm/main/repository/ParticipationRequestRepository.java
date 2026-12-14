package ru.practicum.ewm.main.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.ewm.main.model.ParticipationRequestEntity;
import ru.practicum.ewm.main.model.RequestStatus;

public interface ParticipationRequestRepository extends JpaRepository<ParticipationRequestEntity, Long> {
    List<ParticipationRequestEntity> findByRequesterIdOrderByCreatedAsc(Long requesterId);

    List<ParticipationRequestEntity> findByEventIdOrderByCreatedAsc(Long eventId);

    long countByEventIdAndStatus(Long eventId, RequestStatus status);

    boolean existsByEventIdAndRequesterId(Long eventId, Long requesterId);

    boolean existsByEventIdAndRequesterIdAndStatus(long eventId, long requesterId, RequestStatus status);

    boolean existsByRequesterId(long id);

    @Query("""
            select r.eventId as eventId, count(r) as total from ParticipationRequestEntity r
            where r.eventId in :eventIds and r.status = :status group by r.eventId
            """)
    List<EventCount> countByEventIds(@Param("eventIds") List<Long> eventIds, @Param("status") RequestStatus status);

    interface EventCount {
        Long getEventId();

        Long getTotal();
    }
}
