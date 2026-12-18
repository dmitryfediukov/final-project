package ru.practicum.ewm.main.config;

import io.grpc.StatusRuntimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import ru.practicum.ewm.main.repository.RegistrationOutboxRepository;
import ru.practicum.ewm.stats.proto.ActionTypeProto;
import ru.practicum.stats.client.UserActionsClient;

@Configuration
@Profile("!test")
@EnableScheduling
@Import(UserActionsClient.class)
public class RegistrationDelivery {
    private static final Logger LOG = LoggerFactory.getLogger(RegistrationDelivery.class);

    private final RegistrationOutboxRepository outbox;
    private final UserActionsClient collector;

    public RegistrationDelivery(RegistrationOutboxRepository outbox, UserActionsClient collector) {
        this.outbox = outbox;
        this.collector = collector;
    }

    @Scheduled(fixedDelayString = "${ewm.registration-outbox.delay-ms:1000}")
    public void deliver() {
        for (var action : outbox.findTop50ByOrderByIdAsc()) {
            try {
                collector.send(action.getUserId(), action.getEventId(), ActionTypeProto.ACTION_REGISTER, action.getOccurredAt());
                outbox.deleteById(action.getId());
            } catch (StatusRuntimeException e) {
                LOG.warn("Registration outbox entry {} is queued for retry", action.getId(), e);
                return;
            }
        }
    }
}
