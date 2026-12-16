package ru.practicum.ewm.stats.aggregator;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.stats.avro.RecommendationMessages;
import ru.practicum.ewm.stats.avro.RecommendationMessages.EventSimilarity;

@Service
public class SimilarityAggregator {
    private static final String SELECT_PREVIOUS_WEIGHT = """
            SELECT COALESCE((SELECT weight FROM rec_aggregate.weights WHERE user_id = ? AND event_id = ?), 0)
            """;

    private static final String UPSERT_WEIGHT = """
            INSERT INTO rec_aggregate.weights (user_id, event_id, weight) VALUES (?, ?, ?)
            ON CONFLICT (user_id, event_id) DO UPDATE SET weight = EXCLUDED.weight
            """;

    private static final String ADD_EVENT_WEIGHT = """
            INSERT INTO rec_aggregate.event_totals (event_id, total) VALUES (?, ?)
            ON CONFLICT (event_id) DO UPDATE SET total = event_totals.total + EXCLUDED.total
            """;

    private static final String ADD_PAIR_WEIGHTS = """
            INSERT INTO rec_aggregate.pair_totals (event_a, event_b, total)
            SELECT LEAST(event_id, ?), GREATEST(event_id, ?), LEAST(weight, ?) - LEAST(weight, ?)
            FROM rec_aggregate.weights
            WHERE user_id = ? AND event_id <> ? AND LEAST(weight, ?) > LEAST(weight, ?)
            ON CONFLICT (event_a, event_b) DO UPDATE SET total = pair_totals.total + EXCLUDED.total
            """;

    private static final String SELECT_SIMILARITIES = """
            SELECT t.event_id, COALESCE(p.total, 0) / sqrt(t.total::double precision * changed.total) AS score
            FROM rec_aggregate.event_totals changed
            CROSS JOIN rec_aggregate.event_totals t
            LEFT JOIN rec_aggregate.pair_totals p ON p.event_a = LEAST(t.event_id, ?)
                AND p.event_b = GREATEST(t.event_id, ?)
            WHERE changed.event_id = ? AND t.event_id <> ?
            """;

    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, byte[]> kafka;

    public SimilarityAggregator(JdbcTemplate jdbc, KafkaTemplate<String, byte[]> kafka) {
        this.jdbc = jdbc;
        this.kafka = kafka;
    }

    @KafkaListener(topics = RecommendationMessages.ACTIONS)
    @Transactional
    public void consume(byte[] value) {
        var action = RecommendationMessages.action(value);
        long event = action.eventId();
        long user = action.userId();
        int weight = action.type().weight();

        // A single actions partition orders updates to the shared event and pair sums.
        Integer previous = jdbc.queryForObject(SELECT_PREVIOUS_WEIGHT, Integer.class, user, event);
        int oldWeight = previous == null ? 0 : previous;
        if (weight <= oldWeight) {
            return;
        }
        jdbc.update(UPSERT_WEIGHT, user, event, weight);
        jdbc.update(ADD_EVENT_WEIGHT, event, weight - oldWeight);
        jdbc.update(ADD_PAIR_WEIGHTS, event, event, weight, oldWeight, user, event, weight, oldWeight);

        // A changed event total changes the denominator even when a pair's numerator is unchanged.
        List<EventSimilarity> similarities = jdbc.query(SELECT_SIMILARITIES, (rs, row) -> {
            long other = rs.getLong("event_id");
            return new EventSimilarity(Math.min(event, other), Math.max(event, other),
                    rs.getDouble("score"), action.timestamp());
        }, event, event, event, event);
        var deliveries = similarities.stream()
                .map(pair -> kafka.send(RecommendationMessages.SIMILARITIES, pair.eventA() + ":" + pair.eventB(),
                        RecommendationMessages.encode(pair)))
                .toArray(CompletableFuture<?>[]::new);
        CompletableFuture.allOf(deliveries).orTimeout(6, TimeUnit.SECONDS).join();
    }
}
