package com.investment.approval.application;

import com.investment.approval.catalog.CostCenter;
import com.investment.approval.security.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "investment_applications")
public class InvestmentApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reference_number", nullable = false, unique = true, updatable = false, length = 50)
    private String referenceNumber;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 5000)
    private String description;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cost_center_id", nullable = false)
    private CostCenter costCenter;

    @Column(name = "required_approvals", nullable = false)
    private int requiredApprovals;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "finalized_at")
    private Instant finalizedAt;

    protected InvestmentApplication() {
    }

    public static InvestmentApplication create(String title, String description, BigDecimal amount, String currency,
                                               User requester, CostCenter costCenter, int requiredApprovals,
                                               String referenceNumber) {
        InvestmentApplication application = new InvestmentApplication();
        application.title = title;
        application.description = description;
        application.amount = amount;
        application.currency = currency;
        application.requester = requester;
        application.costCenter = costCenter;
        application.requiredApprovals = requiredApprovals;
        application.referenceNumber = referenceNumber;
        application.status = ApplicationStatus.PENDING;
        Instant now = Instant.now();
        application.createdAt = now;
        application.updatedAt = now;
        return application;
    }

    public void finalizeStatus(ApplicationStatus finalStatus) {
        this.status = finalStatus;
        this.finalizedAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getReferenceNumber() {
        return referenceNumber;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public User getRequester() {
        return requester;
    }

    public CostCenter getCostCenter() {
        return costCenter;
    }

    public int getRequiredApprovals() {
        return requiredApprovals;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getFinalizedAt() {
        return finalizedAt;
    }
}
