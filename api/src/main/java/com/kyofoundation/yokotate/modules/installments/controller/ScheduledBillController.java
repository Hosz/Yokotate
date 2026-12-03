package com.kyofoundation.yokotate.modules.installments.controller;

import com.kyofoundation.yokotate.modules.installments.dto.request.CreateScheduledBillRequest;
import com.kyofoundation.yokotate.modules.installments.dto.request.SettleScheduledBillRequest;
import com.kyofoundation.yokotate.modules.installments.dto.request.UpdateScheduledBillRequest;
import com.kyofoundation.yokotate.modules.installments.dto.response.ScheduledBillResponse;
import com.kyofoundation.yokotate.modules.installments.enums.ScheduledBillStatus;
import com.kyofoundation.yokotate.modules.installments.service.ScheduledBillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Controller enxuto de contas agendadas e recorrentes (RF16).
 */
@RestController
@RequestMapping("/api/v1/bills")
@RequiredArgsConstructor
public class ScheduledBillController {

    private final ScheduledBillService scheduledBillService;

    @PostMapping
    public ResponseEntity<ScheduledBillResponse> createBill(@Valid @RequestBody CreateScheduledBillRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(scheduledBillService.createBill(request));
    }

    @GetMapping
    public ResponseEntity<List<ScheduledBillResponse>> listBills(
            @RequestParam(required = false) ScheduledBillStatus status
    ) {
        return ResponseEntity.ok(scheduledBillService.listBills(status));
    }

    @PutMapping("/{billId}")
    public ResponseEntity<ScheduledBillResponse> updateBill(
            @PathVariable UUID billId,
            @Valid @RequestBody UpdateScheduledBillRequest request
    ) {
        return ResponseEntity.ok(scheduledBillService.updateBill(billId, request));
    }

    @PostMapping("/{billId}/settle")
    public ResponseEntity<ScheduledBillResponse> settleBill(
            @PathVariable UUID billId,
            @Valid @RequestBody SettleScheduledBillRequest request
    ) {
        return ResponseEntity.ok(scheduledBillService.settleBill(billId, request));
    }

    @DeleteMapping("/{billId}")
    public ResponseEntity<Void> deleteBill(@PathVariable UUID billId) {
        scheduledBillService.deleteBill(billId);
        return ResponseEntity.noContent().build();
    }
}
