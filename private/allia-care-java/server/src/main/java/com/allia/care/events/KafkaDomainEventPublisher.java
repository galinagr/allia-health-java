package com.allia.care.events;

import io.micrometer.core.instrument.MeterRegistry;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "events.publisher.type", havingValue = "kafka")
public class KafkaDomainEventPublisher implements DomainEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(KafkaDomainEventPublisher.class);
    private final MeterRegistry meterRegistry;

    public KafkaDomainEventPublisher(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @Override
    public void publish(String eventType, Map<String, Object> payload) {
        try {
            // Stub for future spring-kafka producer wiring.
            log.info("KAFKA_STUB_EVENT type={} payload={}", eventType, payload);
            meterRegistry.counter(
                "domain_events_published_total",
                "publisher", "kafka",
                "result", "success",
                "event_type", safeEventType(eventType)
            ).increment();
        } catch (Exception ex) {
            meterRegistry.counter(
                "domain_events_published_total",
                "publisher", "kafka",
                "result", "failure",
                "event_type", safeEventType(eventType)
            ).increment();
            throw ex;
        }
    }

    private String safeEventType(String eventType) {
        return (eventType == null || eventType.isBlank()) ? "unknown" : eventType;
    }
}
