package com.kyofoundation.yokotate.modules.installments.validator;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import com.kyofoundation.yokotate.common.exception.ConflictException;
import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCard;
import com.kyofoundation.yokotate.modules.accounts.enums.AccountType;
import com.kyofoundation.yokotate.modules.installments.dto.request.CreateInstallmentPlanRequest;
import com.kyofoundation.yokotate.modules.installments.entity.InstallmentItem;
import com.kyofoundation.yokotate.modules.installments.enums.InstallmentItemStatus;
import com.kyofoundation.yokotate.modules.installments.enums.PaymentMethod;
import org.springframework.stereotype.Component;

/**
 * Valida regras de parcelamentos universais (limite de cartão, saldo livre de conta e divisibilidade) (RF12, RN05).
 */
@Component
public class InstallmentValidator {

    public void validatePlanCreation(
            CreateInstallmentPlanRequest request,
            Account account,
            CreditCard creditCard
    ) {
        if (request.description().isBlank()) {
            throw new BadRequestException("A descrição da compra parcelada é obrigatória.");
        }
        if (request.originalTotalCents() < request.totalInstallments()) {
            throw new BadRequestException(
                    "O valor total em centavos deve ser maior ou igual à quantidade de parcelas."
            );
        }
        if (request.firstDueDate() != null && request.firstDueDate().isBefore(request.purchaseDate())) {
            throw new BadRequestException("A data do primeiro vencimento não pode ser anterior à data da compra.");
        }

        if (request.paymentMethod() == PaymentMethod.CREDIT_CARD) {
            if (account.getAccountType() != AccountType.CREDIT_CARD || creditCard == null) {
                throw new BadRequestException("Compras CREDIT_CARD exigem uma conta do tipo cartão de crédito.");
            }
            if (creditCard.calculateAvailableLimitCents() < request.originalTotalCents()) {
                throw new BadRequestException("Limite disponível insuficiente no cartão de crédito.");
            }
        } else {
            if (account.getAccountType() == AccountType.CREDIT_CARD) {
                throw new BadRequestException(
                        "Parcelamentos via BOLETO ou PIX_INSTALLMENT exigem uma conta corrente, carteira ou poupança."
                );
            }
            if (account.calculateFreeBalanceCents() < request.originalTotalCents()) {
                throw new BadRequestException(
                        "Saldo livre insuficiente na conta para reservar o valor total deste parcelamento."
                );
            }
        }
    }

    public void validateItemSettlement(InstallmentItem item) {
        if (item.getStatus() != InstallmentItemStatus.PROJECTED) {
            throw new ConflictException("Esta parcela já foi liquidada ou cancelada.");
        }
    }
}
