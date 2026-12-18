CREATE SCHEMA IF NOT EXISTS rec_analyzer;
CREATE TABLE IF NOT EXISTS rec_analyzer.weights (
    user_id bigint NOT NULL, event_id bigint NOT NULL, weight integer NOT NULL, last_action bigint NOT NULL,
    PRIMARY KEY (user_id, event_id)
);
CREATE INDEX IF NOT EXISTS rec_weight_event_idx ON rec_analyzer.weights (event_id);
CREATE TABLE IF NOT EXISTS rec_analyzer.similarities (
    event_a bigint NOT NULL, event_b bigint NOT NULL, score double precision NOT NULL, occurred_at bigint NOT NULL,
    PRIMARY KEY (event_a, event_b), CHECK (event_a < event_b)
);
CREATE INDEX IF NOT EXISTS rec_similarity_event_b_idx ON rec_analyzer.similarities (event_b);
