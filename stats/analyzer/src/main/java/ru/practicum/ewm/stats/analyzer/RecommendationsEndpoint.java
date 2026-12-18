package ru.practicum.ewm.stats.analyzer;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.util.List;
import java.util.function.Supplier;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.dao.DataAccessException;
import ru.practicum.ewm.stats.proto.InteractionsCountRequestProto;
import ru.practicum.ewm.stats.proto.RecommendationsControllerGrpc;
import ru.practicum.ewm.stats.proto.RecommendedEventProto;
import ru.practicum.ewm.stats.proto.SimilarEventsRequestProto;
import ru.practicum.ewm.stats.proto.UserPredictionsRequestProto;

@GrpcService
public class RecommendationsEndpoint extends RecommendationsControllerGrpc.RecommendationsControllerImplBase {
    private final RecommendationStore store;

    public RecommendationsEndpoint(RecommendationStore store) {
        this.store = store;
    }

    @Override
    public void getRecommendationsForUser(UserPredictionsRequestProto request, StreamObserver<RecommendedEventProto> response) {
        stream(request.getUserId() > 0 && request.getMaxResults() >= 0, response,
                () -> store.recommend(request.getUserId(), request.getMaxResults()));
    }

    @Override
    public void getSimilarEvents(SimilarEventsRequestProto request, StreamObserver<RecommendedEventProto> response) {
        stream(request.getUserId() > 0 && request.getEventId() > 0 && request.getMaxResults() >= 0, response,
                () -> store.similar(request.getEventId(), request.getUserId(), request.getMaxResults()));
    }

    @Override
    public void getInteractionsCount(InteractionsCountRequestProto request, StreamObserver<RecommendedEventProto> response) {
        stream(request.getEventIdList().stream().allMatch(id -> id > 0), response,
                () -> store.counts(request.getEventIdList()));
    }

    private void stream(boolean valid, StreamObserver<RecommendedEventProto> response,
                        Supplier<List<RecommendedEventProto>> load) {
        if (!valid) {
            response.onError(Status.INVALID_ARGUMENT.withDescription("Invalid recommendation request").asRuntimeException());
            return;
        }
        try {
            load.get().forEach(response::onNext);
            response.onCompleted();
        } catch (DataAccessException e) {
            response.onError(Status.UNAVAILABLE.withDescription("Recommendations storage is unavailable").asRuntimeException());
        }
    }
}
