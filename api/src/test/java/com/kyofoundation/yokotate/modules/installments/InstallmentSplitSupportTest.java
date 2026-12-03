package com.kyofoundation.yokotate.modules.installments;

import com.kyofoundation.yokotate.modules.accounts.entity.CreditCard;
import com.kyofoundation.yokotate.modules.installments.support.InstallmentSplitSupport;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InstallmentSplitSupportTest {

    private final InstallmentSplitSupport splitSupport = new InstallmentSplitSupport();

    @Test
    void deveDividirCentavosDeterministicamenteSemPerdaDeArredondamento() {
        List<Long> split = splitSupport.splitAmountsDeterministically(100_00L, 3);
        assertThat(split).containsExactly(33_34L, 33_33L, 33_33L);
        assertThat(split.stream().mapToLong(Long::longValue).sum()).isEqualTo(100_00L);
    }

    @Test
    void deveCalcularMesDaPrimeiraFaturaEVencimentoComClampingDeFevereiro() {
        CreditCard card = CreditCard.builder()
                .closingDay((short) 10)
                .dueDay((short) 31)
                .build();

        assertThat(splitSupport.resolveFirstStatementMonth(LocalDate.of(2026, 2, 10), card))
                .isEqualTo(LocalDate.of(2026, 2, 1));
        assertThat(splitSupport.resolveFirstStatementMonth(LocalDate.of(2026, 2, 11), card))
                .isEqualTo(LocalDate.of(2026, 3, 1));

        assertThat(splitSupport.resolveDueDate(LocalDate.of(2026, 2, 1), (short) 10, (short) 31))
                .isEqualTo(LocalDate.of(2026, 2, 28));
    }
}
