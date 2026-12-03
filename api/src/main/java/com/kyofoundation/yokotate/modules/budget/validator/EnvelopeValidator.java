package com.kyofoundation.yokotate.modules.budget.validator;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import com.kyofoundation.yokotate.common.exception.ConflictException;
import com.kyofoundation.yokotate.common.exception.ForbiddenException;
import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.budget.dto.request.AllocateEnvelopesRequest;
import com.kyofoundation.yokotate.modules.budget.dto.request.TransferEnvelopeAllocationRequest;
import com.kyofoundation.yokotate.modules.budget.entity.BudgetCycle;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import com.kyofoundation.yokotate.modules.budget.enums.CycleStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Valida ciclo aberto, teto do Orçamento Base Zero e invariante RN01 de proteção da Reserva.
 */
@Component
public class EnvelopeValidator {

    public void validateCycleDates(LocalDate startsAt, LocalDate endsAt) {
        if (startsAt != null && endsAt != null && endsAt.isBefore(startsAt)) {
            throw new BadRequestException("A data final do ciclo deve ser igual ou posterior à data inicial.");
        }
    }

    public void validateOpenCycle(BudgetCycle cycle) {
        if (cycle.getStatus() != CycleStatus.OPEN) {
            throw new ConflictException("Não é possível alterar envelopes de um ciclo já fechado.");
        }
    }

    public void validateAllocation(
            BudgetCycle cycle,
            List<Envelope> envelopes,
            AllocateEnvelopesRequest request
    ) {
        validateOpenCycle(cycle);

        long totalAllocated;
        try {
            totalAllocated = Math.addExact(
                    Math.addExact(request.fixedSurvivalCents(), request.reserveDefenseCents()),
                    request.freeLeisureCents()
            );
        } catch (ArithmeticException ex) {
            throw new BadRequestException("A soma das alocações excede o limite numérico permitido.");
        }

        if (totalAllocated > cycle.getReceivedIncomeCents()) {
            throw new BadRequestException(
                    "A soma alocada nos 3 envelopes excede a renda líquida recebida neste ciclo."
            );
        }

        Map<EnvelopeBucket, Envelope> byBucket = envelopes.stream()
                .collect(Collectors.toMap(Envelope::getBucketType, Function.identity()));

        validateEnvelopeMinimumAgainstSpent(byBucket.get(EnvelopeBucket.FIXED_SURVIVAL), request.fixedSurvivalCents());
        validateEnvelopeMinimumAgainstSpent(byBucket.get(EnvelopeBucket.RESERVE_DEFENSE), request.reserveDefenseCents());
        validateEnvelopeMinimumAgainstSpent(byBucket.get(EnvelopeBucket.FREE_LEISURE), request.freeLeisureCents());
    }

    public void validateTransfer(
            BudgetCycle cycle,
            Envelope sourceEnvelope,
            Envelope targetEnvelope,
            TransferEnvelopeAllocationRequest request
    ) {
        validateOpenCycle(cycle);

        if (request.fromBucket() == request.toBucket()) {
            throw new BadRequestException("Os baldes de origem e destino devem ser diferentes.");
        }

        assertReserveShieldIntact(sourceEnvelope, targetEnvelope.getBucketType());

        if (sourceEnvelope.getAllocatedCents() < request.amountCents()) {
            throw new BadRequestException("Saldo alocado insuficiente no envelope de origem para transferência.");
        }

        long remainingAfterTransfer = sourceEnvelope.calculateAvailableCents() - request.amountCents();
        if (remainingAfterTransfer < 0) {
            throw new BadRequestException(
                    "A transferência deixaria o envelope de origem abaixo do valor já comprometido ou gasto."
            );
        }
    }

    /**
     * RN01 (Intocabilidade da Subestação): impede transferência ou compensação automática
     * oriunda do envelope protegido RESERVE_DEFENSE para cobrir FREE_LEISURE.
     */
    public void assertReserveShieldIntact(Envelope sourceEnvelope, EnvelopeBucket targetBucket) {
        if ((sourceEnvelope.isProtectedReserve() || sourceEnvelope.getBucketType() == EnvelopeBucket.RESERVE_DEFENSE)
                && targetBucket == EnvelopeBucket.FREE_LEISURE) {
            throw new ForbiddenException(
                    "RN01: O envelope Reserva/Defesa é protegido e não pode cobrir estouros de Gasto Livre/Lazer."
            );
        }
    }

    private void validateEnvelopeMinimumAgainstSpent(Envelope envelope, long requestedAllocationCents) {
        if (envelope == null) {
            throw new BadRequestException("Ciclo sem os 3 envelopes mestres inicializados.");
        }
        long capacity = Math.addExact(envelope.getCarriedOverCents(), requestedAllocationCents);
        if (capacity < envelope.getSpentCents()) {
            throw new BadRequestException(
                    "A alocação para " + envelope.getBucketType() + " não pode ser menor que o valor já gasto."
            );
        }
    }
}
