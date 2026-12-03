package com.kyofoundation.yokotate.modules.accounts.controller;

import com.kyofoundation.yokotate.modules.accounts.dto.request.CreateAccountRequest;
import com.kyofoundation.yokotate.modules.accounts.dto.request.UpdateAccountRequest;
import com.kyofoundation.yokotate.modules.accounts.dto.response.AccountResponse;
import com.kyofoundation.yokotate.modules.accounts.dto.response.CreditCardStatementResponse;
import com.kyofoundation.yokotate.modules.accounts.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Controller enxuto de contas financeiras, cartões de crédito e faturas (RF02, RF12).
 */
@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.createAccount(request));
    }

    @GetMapping
    public ResponseEntity<List<AccountResponse>> listAccounts() {
        return ResponseEntity.ok(accountService.listAccounts());
    }

    @GetMapping("/{accountId}")
    public ResponseEntity<AccountResponse> getAccount(@PathVariable UUID accountId) {
        return ResponseEntity.ok(accountService.getAccount(accountId));
    }

    @PutMapping("/{accountId}")
    public ResponseEntity<AccountResponse> updateAccount(
            @PathVariable UUID accountId,
            @Valid @RequestBody UpdateAccountRequest request
    ) {
        return ResponseEntity.ok(accountService.updateAccount(accountId, request));
    }

    @GetMapping("/{accountId}/statements")
    public ResponseEntity<List<CreditCardStatementResponse>> listStatements(@PathVariable UUID accountId) {
        return ResponseEntity.ok(accountService.listCreditCardStatements(accountId));
    }
}
