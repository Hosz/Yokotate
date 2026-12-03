package com.kyofoundation.yokotate.modules.installments.validator;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import com.kyofoundation.yokotate.common.exception.ConflictException;
import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.enums.AccountType;
import com.kyofoundation.yokotate.modules.fx.validator.ExchangeRateValidator;
import com.kyofoundation.yokotate.modules.installments.dto.request.UpdateScheduledBillRequest;
import com.kyofoundation.yokotate.modules.installments.entity.ScheduledBill;
import com.kyofoundation.yokotate.modules.installments.enums.ScheduledBillStatus;
import com.kyofoundation.yokotate.modules.installments.repository.InstallmentItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Valida regras de criação, edição, exclusão e liquidação de contas agendadas (RF16).
 */
@Component
@RequiredArgsConstructor
public class ScheduledBillValidator {

    private final ExchangeRateValidator exchangeRateValidator;
    private final InstallmentItemRepository installmentItemRepository;

    public String validateAndResolveCurrency(String rawCurrency) {
        if (rawCurrency == null || rawCurrency.isBlank()) {
            return "BRL";
        }
        return exchangeRateValidator.normalizeAndValidateCurrency(rawCurrency);
    }

    public void validateUpdate(ScheduledBill existing, UpdateScheduledBillRequest request, UUID tenantId) {
        if (existing.getStatus() == ScheduledBillStatus.SETTLED) {
            throw new ConflictException("Contas já liquidadas não podem ser editadas.");
        }
        if (request.description() != null && request.description().isBlank()) {
            throw new BadRequestException("A descrição não pode estar em branco.");
        }
        if (request.status() == ScheduledBillStatus.SETTLED) {
            throw new BadRequestException("Para liquidar uma conta agendada utilize o endpoint /settle.");
        }
        if (installmentItemRepository.existsByScheduledBillIdAndTenantId(existing.getId(), tenantId)) {
            throw new ConflictException(
                    "Esta conta pertence a um plano de parcelamento e não pode ser alterada diretamente."
            );
        }
    }

    public void validateDelete(ScheduledBill existing, UUID tenantId) {
        if (existing.getStatus() == ScheduledBillStatus.SETTLED) {
            throw new ConflictException("Contas já liquidadas não podem ser removidas.");
        }
        if (installmentItemRepository.existsByScheduledBillIdAndTenantId(existing.getId(), tenantId)) {
            throw new ConflictException(
                    "Contas vinculadas a planos de parcelamento não podem ser removidas individualmente."
            );
        }
    }

    public void validateSettlement(ScheduledBill bill, Account payingAccount, UUID tenantId) {
        if (bill.getStatus() == ScheduledBillStatus.SETTLED) {
            throw new ConflictException("Esta conta agendada já foi liquidada.");
        }
        if (installmentItemRepository.existsByScheduledBillIdAndTenantId(bill.getId(), tenantId)) {
            throw new ConflictException(
                    "Esta conta pertence a um parcelamento; liquide pela rota da parcela correspondente."
            );
        }
        if (payingAccount.getAccountType() == AccountType.CREDIT_CARD) {
            throw new BadRequestException("A conta pagadora deve ser uma conta financeira, não cartão de crédito.");
        }
        if (!payingAccount.getCurrency().equals(bill.getCurrency())) {
            throw new BadRequestException("A moeda da conta pagadora deve coincidir com a moeda da conta agendada.");
        }
    }
}
