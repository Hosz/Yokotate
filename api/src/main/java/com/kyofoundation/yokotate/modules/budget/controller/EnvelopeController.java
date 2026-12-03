package com.kyofoundation.yokotate.modules.budget.controller;

import com.kyofoundation.yokotate.modules.budget.dto.request.AllocateEnvelopesRequest;
import com.kyofoundation.yokotate.modules.budget.dto.request.TransferEnvelopeAllocationRequest;
import com.kyofoundation.yokotate.modules.budget.dto.response.BudgetCycleResponse;
import com.kyofoundation.yokotate.modules.budget.service.EnvelopeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller enxuto para alocação dos 3 envelopes mestres OBZ (RF10, RN01).
 */
@RestController
@RequestMapping("/api/v1/envelopes")
@RequiredArgsConstructor
public class EnvelopeController {

    private final EnvelopeService envelopeService;

    @PutMapping("/allocation")
    public ResponseEntity<BudgetCycleResponse> allocateEnvelopes(
            @Valid @RequestBody AllocateEnvelopesRequest request
    ) {
        return ResponseEntity.ok(envelopeService.allocateEnvelopes(request));
    }

    @PostMapping("/transfer")
    public ResponseEntity<BudgetCycleResponse> transferAllocation(
            @Valid @RequestBody TransferEnvelopeAllocationRequest request
    ) {
        return ResponseEntity.ok(envelopeService.transferAllocation(request));
    }
}
