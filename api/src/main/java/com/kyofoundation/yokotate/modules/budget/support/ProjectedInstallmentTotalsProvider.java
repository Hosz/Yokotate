package com.kyofoundation.yokotate.modules.budget.support;

import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/**
 * Porta desacoplada para consultar parcelas projetadas no mês de referência ao abrir um novo ciclo (RN05).
 */
public interface ProjectedInstallmentTotalsProvider {

    Map<EnvelopeBucket, Long> sumProjectedBaseAmountsByBucket(UUID tenantId, LocalDate referenceMonth);
}
