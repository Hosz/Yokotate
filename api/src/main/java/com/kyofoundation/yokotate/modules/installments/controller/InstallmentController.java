package com.kyofoundation.yokotate.modules.installments.controller;

import com.kyofoundation.yokotate.modules.installments.dto.request.CreateInstallmentPlanRequest;
import com.kyofoundation.yokotate.modules.installments.dto.request.SettleInstallmentItemRequest;
import com.kyofoundation.yokotate.modules.installments.dto.response.InstallmentItemResponse;
import com.kyofoundation.yokotate.modules.installments.dto.response.InstallmentPlanResponse;
import com.kyofoundation.yokotate.modules.installments.service.InstallmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Controller enxuto de parcelamentos universais (Cartão, PIX Parcelado e Boleto) (RF12, RN05).
 */
@RestController
@RequestMapping("/api/v1/installments")
@RequiredArgsConstructor
public class InstallmentController {

    private final InstallmentService installmentService;

    @PostMapping
    public ResponseEntity<InstallmentPlanResponse> createPlan(
            @Valid @RequestBody CreateInstallmentPlanRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(installmentService.createPlan(request));
    }

    @GetMapping
    public ResponseEntity<List<InstallmentPlanResponse>> listPlans() {
        return ResponseEntity.ok(installmentService.listPlans());
    }

    @GetMapping("/{planId}")
    public ResponseEntity<InstallmentPlanResponse> getPlan(@PathVariable UUID planId) {
        return ResponseEntity.ok(installmentService.getPlan(planId));
    }

    @PostMapping("/items/{itemId}/settle")
    public ResponseEntity<InstallmentItemResponse> settleItem(
            @PathVariable UUID itemId,
            @Valid @RequestBody(required = false) SettleInstallmentItemRequest request
    ) {
        return ResponseEntity.ok(installmentService.settleItem(itemId, request));
    }
}
