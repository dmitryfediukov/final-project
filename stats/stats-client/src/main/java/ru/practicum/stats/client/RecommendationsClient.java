package ru.practicum.stats.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import net.devh.boot.grpc.client.inject.GrpcClient;
import ru.practicum.ewm.stats.proto.InteractionsCountRequestProto;
import ru.practicum.ewm.stats.proto.RecommendationsControllerGrpc;
import ru.practicum.ewm.stats.proto.RecommendedEventProto;
import ru.practicum.ewm.stats.proto.SimilarEventsRequestProto;
import ru.practicum.ewm.stats.proto.UserPredictionsRequestProto;

public class RecommendationsClient {
    @GrpcClient("analyzer")
    private RecommendationsControllerGrpc.RecommendationsControllerBlockingStub client;

    public List<RecommendedEventProto> recommend(long userId, int limit) {
        return results(client.withDeadlineAfter(2, TimeUnit.SECONDS).getRecommendationsForUser(
                UserPredictionsRequestProto.newBuilder().setUserId(userId).setMaxResults(limit).build()));
    }

    public List<RecommendedEventProto> similar(long eventId, long userId, int limit) {
        return results(client.withDeadlineAfter(2, TimeUnit.SECONDS).getSimilarEvents(
                SimilarEventsRequestProto.newBuilder().setEventId(eventId).setUserId(userId).setMaxResults(limit).build()));
    }

    public List<RecommendedEventProto> interactions(List<Long> ids) {
        return results(client.withDeadlineAfter(2, TimeUnit.SECONDS).getInteractionsCount(
                InteractionsCountRequestProto.newBuilder().addAllEventId(ids).build()));
    }

    private List<RecommendedEventProto> results(Iterator<RecommendedEventProto> stream) {
        List<RecommendedEventProto> result = new ArrayList<>();
        stream.forEachRemaining(result::add);
        return result;
    }
}
