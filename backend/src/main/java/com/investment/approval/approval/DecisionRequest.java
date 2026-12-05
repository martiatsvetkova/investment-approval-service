package com.investment.approval.approval;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DecisionRequest(
        @NotNull Decision decision,
        @Size(max = 2000) String comment) {
}
