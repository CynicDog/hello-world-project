-- Migration 1: the table. Flyway records it in flyway_schema_history and never runs it again.
CREATE TABLE greeting (
    id         BIGSERIAL PRIMARY KEY,
    message    VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
