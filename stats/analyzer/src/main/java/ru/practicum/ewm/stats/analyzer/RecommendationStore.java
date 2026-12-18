package ru.practicum.ewm.stats.analyzer;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Repository;
import java.util.Map;
import ru.practicum.ewm.stats.avro.RecommendationMessages;
import ru.practicum.ewm.stats.proto.RecommendedEventProto;

@Repository
public class RecommendationStore {
    private static final int NEIGHBORS = 10;
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;

    public RecommendationStore(JdbcTemplate jdbc, NamedParameterJdbcTemplate named) {
        this.jdbc = jdbc;
        this.named = named;
    }

    @KafkaListener(topics = RecommendationMessages.ACTIONS)
    public void saveAction(byte[] bytes) {
        var action = RecommendationMessages.action(bytes);
        jdbc.update("""
                INSERT INTO rec_analyzer.weights (user_id, event_id, weight, last_action) VALUES (?, ?, ?, ?)
                ON CONFLICT (user_id, event_id) DO UPDATE SET
                    weight = GREATEST(weights.weight, EXCLUDED.weight),
                    last_action = GREATEST(weights.last_action, EXCLUDED.last_action)
                """, action.userId(), action.eventId(), action.type().weight(), action.timestamp());
    }

    @KafkaListener(topics = RecommendationMessages.SIMILARITIES)
    public void saveSimilarity(byte[] bytes) {
        var pair = RecommendationMessages.similarity(bytes);
        jdbc.update("""
                INSERT INTO rec_analyzer.similarities (event_a, event_b, score, occurred_at) VALUES (?, ?, ?, ?)
                ON CONFLICT (event_a, event_b) DO UPDATE SET score = EXCLUDED.score, occurred_at = EXCLUDED.occurred_at
                """, pair.eventA(), pair.eventB(), pair.score(), pair.timestamp());
    }

    public List<RecommendedEventProto> similar(long event, long user, int limit) {
        return named.query("""
                WITH neighbors AS (
                    SELECT event_b AS event_id, score FROM rec_analyzer.similarities WHERE event_a = :event
                    UNION ALL
                    SELECT event_a, score FROM rec_analyzer.similarities WHERE event_b = :event
                )
                SELECT n.event_id, n.score FROM neighbors n WHERE n.score > 0 AND NOT EXISTS (
                    SELECT 1 FROM rec_analyzer.weights w WHERE w.user_id = :user AND w.event_id = n.event_id
                ) ORDER BY n.score DESC, n.event_id LIMIT :limit
                """, Map.of("event", event, "user", user, "limit", limit),
                (row, i) -> result(row.getLong("event_id"), row.getDouble("score")));
    }

    public List<RecommendedEventProto> recommend(long user, int limit) {
        return named.query("""
                WITH history AS (
                    SELECT event_id, weight, last_action FROM rec_analyzer.weights WHERE user_id = :user
                ), recent AS (
                    SELECT event_id FROM history ORDER BY last_action DESC, event_id LIMIT :limit
                ), links AS (
                    SELECT h.event_id AS seen, s.event_b AS candidate, s.score, h.weight
                    FROM history h JOIN rec_analyzer.similarities s ON s.event_a = h.event_id WHERE s.score > 0
                    UNION ALL
                    SELECT h.event_id, s.event_a, s.score, h.weight
                    FROM history h JOIN rec_analyzer.similarities s ON s.event_b = h.event_id WHERE s.score > 0
                ), candidates AS (
                    SELECT candidate FROM links JOIN recent ON seen = recent.event_id
                    WHERE NOT EXISTS (SELECT 1 FROM history WHERE event_id = links.candidate)
                    GROUP BY candidate ORDER BY max(score) DESC, candidate LIMIT :limit
                ), ranked_neighbors AS (
                    SELECT l.*, row_number() OVER (PARTITION BY candidate ORDER BY score DESC, seen) AS neighbor
                    FROM links l JOIN candidates c USING (candidate)
                )
                SELECT candidate AS event_id, sum(score * weight) / sum(score) / 10.0 AS prediction
                FROM ranked_neighbors WHERE neighbor <= :neighbors
                GROUP BY candidate ORDER BY prediction DESC, candidate
                """, Map.of("user", user, "limit", limit, "neighbors", NEIGHBORS),
                (row, i) -> result(row.getLong("event_id"), row.getDouble("prediction")));
    }

    public List<RecommendedEventProto> counts(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, Double> totals = named.query("""
                SELECT event_id, sum(weight) / 10.0 AS total
                FROM rec_analyzer.weights WHERE event_id IN (:ids) GROUP BY event_id
                """, Map.of("ids", ids), rows -> {
                    Map<Long, Double> result = new java.util.HashMap<>();
                    while (rows.next()) {
                        result.put(rows.getLong("event_id"), rows.getDouble("total"));
                    }
                    return result;
                });
        return ids.stream().distinct().map(id -> result(id, totals.getOrDefault(id, 0.0))).toList();
    }

    private RecommendedEventProto result(long event, double score) {
        return RecommendedEventProto.newBuilder().setEventId(event).setScore(score).build();
    }
}
