package ru.practicum.ewm.stats.collector;

import com.google.protobuf.Empty;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.util.concurrent.TimeUnit;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.kafka.core.KafkaTemplate;
import ru.practicum.ewm.stats.avro.RecommendationMessages;
import ru.practicum.ewm.stats.avro.RecommendationMessages.ActionType;
import ru.practicum.ewm.stats.avro.RecommendationMessages.UserAction;
import ru.practicum.ewm.stats.proto.ActionTypeProto;
import ru.practicum.ewm.stats.proto.UserActionControllerGrpc;
import ru.practicum.ewm.stats.proto.UserActionProto;

@GrpcService
public class UserActionEndpoint extends UserActionControllerGrpc.UserActionControllerImplBase {
    private final KafkaTemplate<String, byte[]> kafka;

    public UserActionEndpoint(KafkaTemplate<String, byte[]> kafka) {
        this.kafka = kafka;
    }

    @Override
    public void collectUserAction(UserActionProto request, StreamObserver<Empty> response) {
        if (request.getUserId() <= 0 || request.getEventId() <= 0 || !request.hasTimestamp()
                || request.getActionType() == ActionTypeProto.UNRECOGNIZED
                || request.getTimestamp().getSeconds() < -62135596800L
                || request.getTimestamp().getSeconds() > 253402300799L
                || request.getTimestamp().getNanos() < 0 || request.getTimestamp().getNanos() >= 1000000000) {
            response.onError(Status.INVALID_ARGUMENT.withDescription("Invalid user action").asRuntimeException());
            return;
        }
        var timestamp = request.getTimestamp();
        long millis = timestamp.getSeconds() * 1000 + timestamp.getNanos() / 1000000;
        ActionType type = switch (request.getActionType()) {
            case ACTION_VIEW -> ActionType.VIEW;
            case ACTION_REGISTER -> ActionType.REGISTER;
            case ACTION_LIKE -> ActionType.LIKE;
            default -> throw new IllegalArgumentException("Unknown action");
        };
        var action = new UserAction(request.getUserId(), request.getEventId(), type, millis);
        try {
            kafka.send(RecommendationMessages.ACTIONS, Long.toString(action.userId()), RecommendationMessages.encode(action))
                    .orTimeout(5, TimeUnit.SECONDS)
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            response.onError(Status.UNAVAILABLE.withDescription("Kafka is unavailable").asRuntimeException());
                        } else {
                            response.onNext(Empty.getDefaultInstance());
                            response.onCompleted();
                        }
                    });
        } catch (RuntimeException e) {
            response.onError(Status.UNAVAILABLE.withDescription("Kafka is unavailable").asRuntimeException());
        }
    }
}
