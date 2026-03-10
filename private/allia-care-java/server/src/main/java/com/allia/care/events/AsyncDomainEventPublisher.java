package com.allia.care.events;

import java.util.Map;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@Primary
@ConditionalOnProperty(name = "events.publisher.type", havingValue = "async", matchIfMissing = true)
public class AsyncDomainEventPublisher implements DomainEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(AsyncDomainEventPublisher.class);
    private final MeterRegistry meterRegistry;

    public AsyncDomainEventPublisher(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @Override
    @Async("domainEventExecutor")
    public void publish(String eventType, Map<String, Object> payload) {
        try {
            log.info("ASYNC_EVENT type={} payload={}", eventType, payload);
            meterRegistry.counter(
                "domain_events_published_total",
                "publisher", "async",
                "result", "success",
                "event_type", safeEventType(eventType)
            ).increment();
        } catch (Exception ex) {
            meterRegistry.counter(
                "domain_events_published_total",
                "publisher", "async",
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
