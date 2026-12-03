package com.kyofoundation.yokotate.modules.budget;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import com.kyofoundation.yokotate.common.exception.ForbiddenException;
import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.budget.dto.request.AllocateEnvelopesRequest;
import com.kyofoundation.yokotate.modules.budget.entity.BudgetCycle;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import com.kyofoundation.yokotate.modules.budget.enums.CycleStatus;
import com.kyofoundation.yokotate.modules.budget.support.DailyBuyingPowerSupport;
import com.kyofoundation.yokotate.modules.budget.validator.EnvelopeValidator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DailyBuyingPowerAndShieldUnitTest {

    private final DailyBuyingPowerSupport buyingPowerSupport = new DailyBuyingPowerSupport();
    private final EnvelopeValidator envelopeValidator = new EnvelopeValidator();

    @Test
    void deveCalcularPoderDeCompraDiarioApenasSobreDiasUteisRestantes() {
        // Segunda-feira 2026-12-07 até Domingo 2026-12-13 = 5 dias úteis (seg..sex)
        long businessDays = buyingPowerSupport.calculateRemainingBusinessDays(
                LocalDate.of(2026, 12, 7),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 13)
        );
        assertThat(businessDays).isEqualTo(5L);

        Envelope freeLeisure = Envelope.builder()
                .id(UUID.randomUUID())
                .bucketType(EnvelopeBucket.FREE_LEISURE)
                .carriedOverCents(10_000L)
                .allocatedCents(50_000L)
                .spentCents(5_000L)
                .preCommittedInstallmentsCents(5_000L)
                .protectedReserve(false)
                .build();

        // Livre = 100 + 500 - 50 - 50 = 500 BRL (50.000 cents) / 5 dias = 10.000 cents/dia
        assertThat(buyingPowerSupport.calculateDailyBuyingPowerCents(List.of(freeLeisure), businessDays))
                .isEqualTo(10_000L);

        // Estouro zera o poder de compra diário
        freeLeisure.setSpentCents(70_000L);
        assertThat(buyingPowerSupport.calculateDailyBuyingPowerCents(List.of(freeLeisure), businessDays))
                .isZero();
    }

    @Test
    void deveBloquearQuebraDaTravaDaReservaEAlocacaoAcimaDaRenda() {
        Envelope reserve = Envelope.builder()
                .id(UUID.randomUUID())
                .bucketType(EnvelopeBucket.RESERVE_DEFENSE)
                .carriedOverCents(0L)
                .allocatedCents(100_000L)
                .spentCents(0L)
                .preCommittedInstallmentsCents(0L)
                .protectedReserve(true)
                .build();

        assertThatThrownBy(() -> envelopeValidator.assertReserveShieldIntact(reserve, EnvelopeBucket.FREE_LEISURE))
                .isInstanceOf(ForbiddenException.class);

        BudgetCycle cycle = BudgetCycle.builder()
                .id(UUID.randomUUID())
                .receivedIncomeCents(100_000L)
                .status(CycleStatus.OPEN)
                .build();

        Envelope fixed = Envelope.builder()
                .id(UUID.randomUUID())
                .bucketType(EnvelopeBucket.FIXED_SURVIVAL)
                .carriedOverCents(0L)
                .allocatedCents(0L)
                .spentCents(0L)
                .preCommittedInstallmentsCents(0L)
                .build();
        Envelope free = Envelope.builder()
                .id(UUID.randomUUID())
                .bucketType(EnvelopeBucket.FREE_LEISURE)
                .carriedOverCents(0L)
                .allocatedCents(0L)
                .spentCents(0L)
                .preCommittedInstallmentsCents(0L)
                .build();

        AllocateEnvelopesRequest exceeding = new AllocateEnvelopesRequest(null, 50_000L, 40_000L, 20_000L);
        assertThatThrownBy(() -> envelopeValidator.validateAllocation(cycle, List.of(fixed, reserve, free), exceeding))
                .isInstanceOf(BadRequestException.class);
    }
}
