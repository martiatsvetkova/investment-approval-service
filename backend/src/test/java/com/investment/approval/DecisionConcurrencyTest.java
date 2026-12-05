package com.investment.approval;

import com.investment.approval.application.ApplicationService;
import com.investment.approval.application.CreateApplicationRequest;
import com.investment.approval.approval.Decision;
import com.investment.approval.approval.DecisionRequest;
import com.investment.approval.approval.DecisionService;
import com.investment.approval.catalog.CategoryRepository;
import com.investment.approval.catalog.CostCenterRepository;
import com.investment.approval.common.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Concurrency test for the approval workflow: two approvers race to finalize the same
 * application. Thanks to PESSIMISTIC_WRITE exactly one final transition must happen and
 * the second attempt must fail. Runs without {@code @Transactional} so each service call
 * uses its own transaction.
 */
class DecisionConcurrencyTest extends AbstractIntegrationTest {

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private DecisionService decisionService;

    @Autowired
    private CategoryRepository categories;

    @Autowired
    private CostCenterRepository costCenters;

    @Test
    void concurrentFinalApproves_singleFinalTransition() throws Exception {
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

        // amount 1000.00 -> exactly one approval required
        long id = applicationService.create(new CreateApplicationRequest(
                "Concurrent", "concurrency test", new BigDecimal("1000.00"), "EUR", category, costCenter), "alice").id();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);

            Future<Boolean> bob = executor.submit(approveTask(id, "bob", ready, start));
            Future<Boolean> carol = executor.submit(approveTask(id, "carol", ready, start));

            ready.await();
            start.countDown();

            boolean bobResult = bob.get(10, TimeUnit.SECONDS);
            boolean carolResult = carol.get(10, TimeUnit.SECONDS);
            assertTrue(bobResult ^ carolResult, "Exactly one approver must finalize the application");
        } finally {
            executor.shutdownNow();
        }
    }

    private Callable<Boolean> approveTask(long id, String username, CountDownLatch ready, CountDownLatch start) {
        return () -> {
            ready.countDown();
            start.await();
            try {
                decisionService.decide(id, new DecisionRequest(Decision.APPROVE, null), username);
                return true;
            } catch (ConflictException e) {
                return false;
            }
        };
    }
}
