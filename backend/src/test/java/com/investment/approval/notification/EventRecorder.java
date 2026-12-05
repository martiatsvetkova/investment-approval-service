package com.investment.approval.notification;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Test-only AFTER_COMMIT listener that records finalized events so tests can assert
 * that events fire only when the decision transaction actually commits.
 */
@Component
public class EventRecorder {

    private final List<InvestmentApplicationFinalizedEvent> events = new CopyOnWriteArrayList<>();

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onFinalized(InvestmentApplicationFinalizedEvent event) {
        events.add(event);
    }

    public List<InvestmentApplicationFinalizedEvent> events() {
        return List.copyOf(events);
    }

    public void clear() {
        events.clear();
    }
}
