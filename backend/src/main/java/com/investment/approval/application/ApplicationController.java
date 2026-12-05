package com.investment.approval.application;

import com.investment.approval.common.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<InvestmentApplicationResponse> create(@Valid @RequestBody CreateApplicationRequest request,
                                                                Authentication authentication) {
        InvestmentApplicationResponse created = service.create(request, authentication.getName());
        return ResponseEntity.created(URI.create("/api/v1/applications/" + created.id())).body(created);
    }

    @GetMapping
    public PageResponse<InvestmentApplicationResponse> list(@RequestParam(required = false) ApplicationStatus status,
                                                            @RequestParam(defaultValue = "0") int page,
                                                            @RequestParam(defaultValue = "20") int size,
                                                            Authentication authentication) {
        return service.list(status, page, size, authentication.getName());
    }

    @GetMapping("/{id}")
    public InvestmentApplicationResponse get(@PathVariable Long id, Authentication authentication) {
        return service.get(id, authentication.getName());
    }
}
