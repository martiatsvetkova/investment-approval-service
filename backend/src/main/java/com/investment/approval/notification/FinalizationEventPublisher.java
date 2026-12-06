package com.investment.approval.notification;

/**
 * Application-level port for publishing finalization events. Expresses the domain's
 * intent ("an investment application was finalized") independently of the concrete
 * delivery mechanism, which today is Spring's in-process {@code ApplicationEventPublisher}.
 */
public interface FinalizationEventPublisher {

    void publish(InvestmentApplicationFinalizedEvent event);
}
