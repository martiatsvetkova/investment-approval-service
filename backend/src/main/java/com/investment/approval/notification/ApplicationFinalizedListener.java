package com.investment.approval.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Demo notification handler. Runs only after the decision transaction commits, so a
 * rollback or an intermediate vote never produces a notification.
 */
@Component
public class ApplicationFinalizedListener {

    private static final Logger log = LoggerFactory.getLogger(ApplicationFinalizedListener.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onFinalized(InvestmentApplicationFinalizedEvent event) {
        log.info("Investment application finalized: eventId={}, applicationId={}, requesterId={}, status={}",
                event.eventId(), event.applicationId(), event.requesterId(), event.status());
    }
}
