package com.kyofoundation.yokotate.modules.fx.controller;

import com.kyofoundation.yokotate.modules.fx.dto.request.CreateExchangeRateRequest;
import com.kyofoundation.yokotate.modules.fx.dto.response.ExchangeRateResponse;
import com.kyofoundation.yokotate.modules.fx.service.ExchangeRateService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controller enxuto para cadastro manual, consulta e sincronização segura de cotações cambiais.
 */
@RestController
@RequestMapping("/api/v1/fx")
@RequiredArgsConstructor
public class ExchangeRateController {

    private final ExchangeRateService exchangeRateService;

    @PostMapping("/rates")
    public ResponseEntity<ExchangeRateResponse> registerManualRate(
            @Valid @RequestBody CreateExchangeRateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(exchangeRateService.registerManualRate(request));
    }

    @PostMapping("/sync-ptax")
    public ResponseEntity<ExchangeRateResponse> syncPtax(
            @RequestParam @NotBlank @Size(min = 3, max = 3) String currency
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(exchangeRateService.syncFromBcbPtax(currency));
    }

    @GetMapping("/rates")
    public ResponseEntity<List<ExchangeRateResponse>> listRecentRates() {
        return ResponseEntity.ok(exchangeRateService.listRecentRates());
    }
}
