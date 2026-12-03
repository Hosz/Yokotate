package com.kyofoundation.yokotate.modules.installments.support;

import com.kyofoundation.yokotate.modules.accounts.entity.CreditCard;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Calcula divisão determinística de parcelas sem perda de centavos e datas de faturas de cartão.
 */
@Component
public class InstallmentSplitSupport {

    public List<Long> splitAmountsDeterministically(long totalCents, int installmentsCount) {
        long baseQuota = totalCents / installmentsCount;
        long remainder = totalCents % installmentsCount;

        List<Long> parts = new ArrayList<>(installmentsCount);
        for (int i = 0; i < installmentsCount; i++) {
            long amount = (i == 0) ? Math.addExact(baseQuota, remainder) : baseQuota;
            parts.add(amount);
        }
        return parts;
    }

    public LocalDate resolveFirstStatementMonth(LocalDate purchaseDate, CreditCard creditCard) {
        LocalDate baseMonth = purchaseDate.withDayOfMonth(1);
        if (purchaseDate.getDayOfMonth() <= creditCard.getClosingDay()) {
            return baseMonth;
        }
        return baseMonth.plusMonths(1);
    }

    public LocalDate resolveClosingDate(LocalDate referenceMonth, short closingDay) {
        int safeDay = Math.min(closingDay, referenceMonth.lengthOfMonth());
        return referenceMonth.withDayOfMonth(safeDay);
    }

    public LocalDate resolveDueDate(LocalDate referenceMonth, short closingDay, short dueDay) {
        LocalDate dueMonth = dueDay < closingDay ? referenceMonth.plusMonths(1) : referenceMonth;
        int safeDay = Math.min(dueDay, dueMonth.lengthOfMonth());
        return dueMonth.withDayOfMonth(safeDay);
    }
}
