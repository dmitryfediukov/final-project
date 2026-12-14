package ru.practicum.ewm.main.model;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "registration_outbox")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RegistrationAction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private long userId;
    @Column(nullable = false)
    private long eventId;
    @Column(nullable = false)
    private Instant occurredAt;

    public RegistrationAction(long userId, long eventId, Instant occurredAt) {
        this.userId = userId;
        this.eventId = eventId;
        this.occurredAt = occurredAt;
    }
}
