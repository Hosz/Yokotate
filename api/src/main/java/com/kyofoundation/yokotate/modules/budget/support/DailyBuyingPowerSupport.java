package com.kyofoundation.yokotate.modules.budget.support;

import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.budget.entity.BudgetCycle;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Calcula o Poder de Compra Diário (RF11) dividindo o saldo livre do envelope
 * discricionário pelos dias úteis restantes até o fim do ciclo.
 */
@Component
public class DailyBuyingPowerSupport {

    public long calculateRemainingBusinessDays(BudgetCycle cycle, String timezone) {
        ZoneId zoneId = ZoneId.of(timezone != null && !timezone.isBlank() ? timezone : "America/Sao_Paulo");
        LocalDate today = LocalDate.now(zoneId);
        return calculateRemainingBusinessDays(today, cycle.getStartsAt(), cycle.getEndsAt());
    }

    public long calculateRemainingBusinessDays(LocalDate referenceDate, LocalDate startsAt, LocalDate endsAt) {
        LocalDate effectiveStart = referenceDate.isAfter(startsAt) ? referenceDate : startsAt;
        if (effectiveStart.isAfter(endsAt)) {
            return 0L;
        }

        long businessDays = 0L;
        LocalDate cursor = effectiveStart;
        while (!cursor.isAfter(endsAt)) {
            DayOfWeek day = cursor.getDayOfWeek();
            if (day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY) {
                businessDays++;
            }
            cursor = cursor.plusDays(1);
        }
        return businessDays;
    }

    public long calculateDailyBuyingPowerCents(List<Envelope> envelopes, long remainingBusinessDays) {
        Envelope freeLeisure = envelopes.stream()
                .filter(env -> env.getBucketType() == EnvelopeBucket.FREE_LEISURE)
                .findFirst()
                .orElse(null);

        if (freeLeisure == null) {
            return 0L;
        }

        long freeRemaining = freeLeisure.calculateAvailableCents();
        if (freeRemaining <= 0L) {
            return 0L;
        }

        long divisor = Math.max(1L, remainingBusinessDays);
        return freeRemaining / divisor;
    }
}
