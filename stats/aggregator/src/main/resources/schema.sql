CREATE SCHEMA IF NOT EXISTS rec_aggregate;
CREATE TABLE IF NOT EXISTS rec_aggregate.weights (
    user_id bigint NOT NULL, event_id bigint NOT NULL, weight integer NOT NULL,
    PRIMARY KEY (user_id, event_id)
);
CREATE TABLE IF NOT EXISTS rec_aggregate.event_totals (
    event_id bigint PRIMARY KEY, total bigint NOT NULL
);
CREATE TABLE IF NOT EXISTS rec_aggregate.pair_totals (
    event_a bigint NOT NULL, event_b bigint NOT NULL, total bigint NOT NULL,
    PRIMARY KEY (event_a, event_b), CHECK (event_a < event_b)
);
