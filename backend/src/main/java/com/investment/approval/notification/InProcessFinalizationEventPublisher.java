package com.investment.approval.notification;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * In-process implementation of {@link FinalizationEventPublisher} backed by Spring's
 * {@link ApplicationEventPublisher}. A broker-backed implementation could replace this
 * without changing the business logic that depends on the port.
 */
@Component
public class InProcessFinalizationEventPublisher implements FinalizationEventPublisher {

    private final ApplicationEventPublisher publisher;

    public InProcessFinalizationEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publish(InvestmentApplicationFinalizedEvent event) {
        publisher.publishEvent(event);
    }
}
