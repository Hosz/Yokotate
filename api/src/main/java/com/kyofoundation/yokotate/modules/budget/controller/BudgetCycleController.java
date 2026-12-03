package com.kyofoundation.yokotate.modules.budget.controller;

import com.kyofoundation.yokotate.modules.budget.dto.request.OpenBudgetCycleRequest;
import com.kyofoundation.yokotate.modules.budget.dto.request.PayoutTodayRequest;
import com.kyofoundation.yokotate.modules.budget.dto.response.BudgetCycleResponse;
import com.kyofoundation.yokotate.modules.budget.service.BudgetCycleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controller enxuto para ciclos orçamentários OBZ e gatilho "Recebi hoje" (RF10, RF11).
 */
@RestController
@RequestMapping("/api/v1/budget/cycles")
@RequiredArgsConstructor
public class BudgetCycleController {

    private final BudgetCycleService budgetCycleService;

    @PostMapping("/open")
    public ResponseEntity<BudgetCycleResponse> openCycle(
            @Valid @RequestBody(required = false) OpenBudgetCycleRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(budgetCycleService.openCycle(request));
    }

    @PostMapping("/payout-today")
    public ResponseEntity<BudgetCycleResponse> payoutToday(
            @Valid @RequestBody(required = false) PayoutTodayRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(budgetCycleService.triggerPayoutToday(request));
    }

    @GetMapping("/current")
    public ResponseEntity<BudgetCycleResponse> getCurrentCycle() {
        return ResponseEntity.ok(budgetCycleService.getCurrentOpenCycle());
    }

    @GetMapping
    public ResponseEntity<List<BudgetCycleResponse>> listCycles() {
        return ResponseEntity.ok(budgetCycleService.listCycles());
    }
}
