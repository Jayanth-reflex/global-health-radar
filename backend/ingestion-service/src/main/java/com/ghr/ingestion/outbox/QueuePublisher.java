package com.ghr.ingestion.outbox;

/** Publishes a JSON payload onto a named durable queue. */
public interface QueuePublisher {
    void publish(String queue, String jsonPayload);
}
