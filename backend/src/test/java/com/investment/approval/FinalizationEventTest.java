package com.investment.approval;

import com.investment.approval.application.ApplicationService;
import com.investment.approval.application.ApplicationStatus;
import com.investment.approval.application.CreateApplicationRequest;
import com.investment.approval.approval.Decision;
import com.investment.approval.approval.DecisionRequest;
import com.investment.approval.approval.DecisionService;
import com.investment.approval.catalog.CategoryRepository;
import com.investment.approval.catalog.CostCenterRepository;
import com.investment.approval.notification.EventRecorder;
import com.investment.approval.notification.InvestmentApplicationFinalizedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the finalization event fires only after the decision transaction commits:
 * on a final transition, and never on an intermediate vote or a rollback.
 */
class FinalizationEventTest extends AbstractIntegrationTest {

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private DecisionService decisionService;

    @Autowired
    private EventRecorder recorder;

    @Autowired
    private ApplicationEventPublisher publisher;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private CategoryRepository categories;

    @Autowired
    private CostCenterRepository costCenters;

    @BeforeEach
    void clearEvents() {
        recorder.clear();
    }

    private long createApplication(String requester, String amount) {
        long category = categories.findAll().stream()
                .filter(c -> "IT Equipment".equals(c.getName()))
                .findFirst()
                .orElseThrow()
                .getId();
        long costCenter = costCenters.findAll().stream()
                .filter(c -> "Engineering".equals(c.getName()))
                .findFirst()
                .orElseThrow()
                .getId();
        return applicationService.create(new CreateApplicationRequest(
                "Event test", "d", new BigDecimal(amount), "EUR", category, costCenter), requester).id();
    }

    @Test
    void finalApprovePublishesEventAfterCommit() {
        long id = createApplication("alice", "1000.00"); // needs 1 approval

        decisionService.decide(id, new DecisionRequest(Decision.APPROVE, null), "bob");

        List<InvestmentApplicationFinalizedEvent> events = recorder.events();
        assertEquals(1, events.size());
        assertEquals(id, events.get(0).applicationId());
        assertEquals(ApplicationStatus.APPROVED, events.get(0).status());
    }

    @Test
    void finalRejectPublishesEvent() {
        long id = createApplication("alice", "1000.00");

        decisionService.decide(id, new DecisionRequest(Decision.REJECT, null), "bob");

        List<InvestmentApplicationFinalizedEvent> events = recorder.events();
        assertEquals(1, events.size());
        assertEquals(id, events.get(0).applicationId());
        assertEquals(ApplicationStatus.REJECTED, events.get(0).status());
    }

    @Test
    void intermediateApprovePublishesNoEvent() {
        long id = createApplication("alice", "2000.00"); // needs 2 approvals

        decisionService.decide(id, new DecisionRequest(Decision.APPROVE, null), "bob"); // 1/2 -> PENDING

        assertTrue(recorder.events().isEmpty());
    }

    @Test
    void rollbackPublishesNoEvent() {
        InvestmentApplicationFinalizedEvent event =
                InvestmentApplicationFinalizedEvent.of(1L, 1L, ApplicationStatus.APPROVED);

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            publisher.publishEvent(event);
            status.setRollbackOnly();
        });

        assertTrue(recorder.events().isEmpty());
    }
}
