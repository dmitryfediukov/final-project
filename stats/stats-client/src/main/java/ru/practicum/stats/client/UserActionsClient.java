package ru.practicum.stats.client;

import com.google.protobuf.Timestamp;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import net.devh.boot.grpc.client.inject.GrpcClient;
import ru.practicum.ewm.stats.proto.ActionTypeProto;
import ru.practicum.ewm.stats.proto.UserActionControllerGrpc;
import ru.practicum.ewm.stats.proto.UserActionProto;

public class UserActionsClient {
    @GrpcClient("collector")
    private UserActionControllerGrpc.UserActionControllerBlockingStub client;

    public void send(long userId, long eventId, ActionTypeProto action) {
        send(userId, eventId, action, Instant.now());
    }

    public void send(long userId, long eventId, ActionTypeProto action, Instant now) {
        var timestamp = Timestamp.newBuilder().setSeconds(now.getEpochSecond()).setNanos(now.getNano()).build();
        client.withDeadlineAfter(3, TimeUnit.SECONDS).collectUserAction(UserActionProto.newBuilder()
                .setUserId(userId).setEventId(eventId).setActionType(action).setTimestamp(timestamp).build());
    }
}
