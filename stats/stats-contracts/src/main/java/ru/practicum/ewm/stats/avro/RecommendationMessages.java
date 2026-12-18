package ru.practicum.ewm.stats.avro;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericDatumWriter;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.DecoderFactory;
import org.apache.avro.io.EncoderFactory;

public final class RecommendationMessages {
    public static final String ACTIONS = "stats.user-actions.v1";
    public static final String SIMILARITIES = "stats.events-similarity.v1";

    private static final Schema ACTION_SCHEMA = schema("UserActionAvro");
    private static final Schema SIMILARITY_SCHEMA = schema("EventSimilarityAvro");

    private RecommendationMessages() {
    }

    public enum ActionType {
        VIEW(4), REGISTER(8), LIKE(10);

        private final int weight;

        ActionType(int weight) {
            this.weight = weight;
        }

        public int weight() {
            return weight;
        }
    }

    public record UserAction(long userId, long eventId, ActionType type, long timestamp) {
    }

    public record EventSimilarity(long eventA, long eventB, double score, long timestamp) {
    }

    public static byte[] encode(UserAction action) {
        GenericRecord record = new GenericData.Record(ACTION_SCHEMA);
        record.put("userId", action.userId());
        record.put("eventId", action.eventId());
        record.put("actionType", new GenericData.EnumSymbol(ACTION_SCHEMA.getField("actionType").schema(), action.type()));
        record.put("timestamp", action.timestamp());
        return encode(record);
    }

    public static UserAction action(byte[] bytes) {
        GenericRecord record = decode(ACTION_SCHEMA, bytes);
        return new UserAction((long) record.get("userId"), (long) record.get("eventId"),
                ActionType.valueOf(record.get("actionType").toString()), (long) record.get("timestamp"));
    }

    public static byte[] encode(EventSimilarity similarity) {
        GenericRecord record = new GenericData.Record(SIMILARITY_SCHEMA);
        record.put("eventA", similarity.eventA());
        record.put("eventB", similarity.eventB());
        record.put("score", similarity.score());
        record.put("timestamp", similarity.timestamp());
        return encode(record);
    }

    public static EventSimilarity similarity(byte[] bytes) {
        GenericRecord record = decode(SIMILARITY_SCHEMA, bytes);
        return new EventSimilarity((long) record.get("eventA"), (long) record.get("eventB"),
                (double) record.get("score"), (long) record.get("timestamp"));
    }

    private static Schema schema(String name) {
        try (InputStream stream = RecommendationMessages.class.getResourceAsStream("/avro/" + name + ".avsc")) {
            if (stream == null) {
                throw new IllegalStateException("Missing Avro schema " + name);
            }
            return new Schema.Parser().parse(stream);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load Avro schema " + name, e);
        }
    }

    private static byte[] encode(GenericRecord record) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            var encoder = EncoderFactory.get().directBinaryEncoder(output, null);
            new GenericDatumWriter<GenericRecord>(record.getSchema()).write(record, encoder);
            encoder.flush();
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot encode Avro message", e);
        }
    }

    private static GenericRecord decode(Schema schema, byte[] bytes) {
        try {
            var decoder = DecoderFactory.get().binaryDecoder(bytes, null);
            return new GenericDatumReader<GenericRecord>(schema).read(null, decoder);
        } catch (IOException e) {
            throw new IllegalArgumentException("Invalid Avro message", e);
        }
    }
}
