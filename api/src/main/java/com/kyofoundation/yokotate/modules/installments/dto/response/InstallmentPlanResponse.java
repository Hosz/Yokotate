package com.kyofoundation.yokotate.modules.installments.dto.response;

import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.installments.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Plano de parcelamento universal com visão dupla (total comprometido + parcelas mensais).
 */
public record InstallmentPlanResponse(
        UUID id,
        UUID accountId,
        PaymentMethod paymentMethod,
        UUID categoryId,
        EnvelopeBucket envelopeBucket,
        String description,
        long originalTotalCents,
        String originalCurrency,
        BigDecimal fxRate,
        long baseTotalCents,
        short totalInstallments,
        LocalDate purchaseDate,
        Instant createdAt,
        List<InstallmentItemResponse> items
) {
}
