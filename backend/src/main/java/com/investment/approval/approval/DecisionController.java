package com.investment.approval.approval;

import com.investment.approval.application.InvestmentApplicationResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications")
public class DecisionController {

    private final DecisionService service;

    public DecisionController(DecisionService service) {
        this.service = service;
    }

    @PostMapping("/{id}/decisions")
    public InvestmentApplicationResponse decide(@PathVariable Long id,
                                                @Valid @RequestBody DecisionRequest request,
                                                Authentication authentication) {
        return service.decide(id, request, authentication.getName());
    }
}
