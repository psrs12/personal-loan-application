package com.loanapp.orchestrator.controller;

import com.loanapp.orchestrator.model.LoanApplication;
import com.loanapp.orchestrator.service.OrchestratorService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/applications")
public class OrchestratorController {

    private final OrchestratorService orchestrator;

    public OrchestratorController(OrchestratorService orchestrator) {
        this.orchestrator = orchestrator;
    }

    public record InitiateRequest(
        @NotBlank String applicantId,
        @NotNull @Positive Double requestedAmount,
        @NotBlank String currency,
        @NotNull @Positive Integer tenureMonths
    ) {}

    @PostMapping
    public ResponseEntity<LoanApplication> initiate(@Valid @RequestBody InitiateRequest req) {
        var app = orchestrator.initiate(req.applicantId(), req.requestedAmount(),
                req.currency(), req.tenureMonths());
        return ResponseEntity.ok(app);
    }

    @GetMapping("/{id}")
    public ResponseEntity<LoanApplication> getStatus(@PathVariable String id) {
        var app = orchestrator.getApplication(id);
        if (app == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(app);
    }
}
