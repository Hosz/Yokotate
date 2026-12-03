package com.kyofoundation.yokotate.modules.installments.support;

import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.budget.support.ProjectedInstallmentTotalsProvider;
import com.kyofoundation.yokotate.modules.fx.support.FxArithmeticSupport;
import com.kyofoundation.yokotate.modules.installments.entity.InstallmentItem;
import com.kyofoundation.yokotate.modules.installments.enums.InstallmentItemStatus;
import com.kyofoundation.yokotate.modules.installments.repository.InstallmentItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fornece somatórios de parcelas projetadas por balde para inicialização automática de novos ciclos (RN05).
 */
@Component
@RequiredArgsConstructor
public class InstallmentPreCommitmentProvider implements ProjectedInstallmentTotalsProvider {

    private final InstallmentItemRepository installmentItemRepository;
    private final FxArithmeticSupport fxArithmeticSupport;

    @Override
    public Map<EnvelopeBucket, Long> sumProjectedBaseAmountsByBucket(UUID tenantId, LocalDate referenceMonth) {
        List<InstallmentItem> items = installmentItemRepository.findWithPlanByTenantAndMonthAndStatus(
                tenantId,
                referenceMonth.withDayOfMonth(1),
                InstallmentItemStatus.PROJECTED
        );

        Map<EnvelopeBucket, Long> totals = new EnumMap<>(EnvelopeBucket.class);
        for (InstallmentItem item : items) {
            EnvelopeBucket bucket = item.getPlan().getEnvelopeBucket();
            long baseAmount = fxArithmeticSupport.convertCents(
                    item.getAmountCents(),
                    item.getPlan().getFxRate()
            );
            totals.merge(bucket, baseAmount, Math::addExact);
        }
        return totals;
    }
}
