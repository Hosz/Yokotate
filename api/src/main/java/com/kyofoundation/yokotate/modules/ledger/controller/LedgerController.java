package com.kyofoundation.yokotate.modules.ledger.controller;

import com.kyofoundation.yokotate.modules.ledger.dto.request.PostLedgerEntryRequest;
import com.kyofoundation.yokotate.modules.ledger.dto.request.ReverseLedgerEntryRequest;
import com.kyofoundation.yokotate.modules.ledger.dto.response.LedgerEntryResponse;
import com.kyofoundation.yokotate.modules.ledger.service.LedgerPostingService;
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
 * Controller enxuto do motor de Ledger append-only e estornos (RNF09).
 */
@RestController
@RequestMapping("/api/v1/ledger/entries")
@RequiredArgsConstructor
public class LedgerController {

    private final LedgerPostingService ledgerPostingService;

    @PostMapping
    public ResponseEntity<LedgerEntryResponse> postEntry(@Valid @RequestBody PostLedgerEntryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ledgerPostingService.postManualEntry(request));
    }

    @PostMapping("/{entryId}/reverse")
    public ResponseEntity<LedgerEntryResponse> reverseEntry(
            @PathVariable UUID entryId,
            @Valid @RequestBody(required = false) ReverseLedgerEntryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ledgerPostingService.reverseEntry(entryId, request));
    }

    @GetMapping
    public ResponseEntity<List<LedgerEntryResponse>> listRecentEntries() {
        return ResponseEntity.ok(ledgerPostingService.listRecentEntries());
    }
}
