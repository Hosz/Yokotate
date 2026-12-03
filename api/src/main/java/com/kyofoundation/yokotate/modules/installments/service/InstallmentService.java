package com.kyofoundation.yokotate.modules.installments.service;

import com.kyofoundation.yokotate.common.security.TenantContext;
import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCard;
import com.kyofoundation.yokotate.modules.accounts.finder.AccountFinder;
import com.kyofoundation.yokotate.modules.accounts.finder.CategoryFinder;
import com.kyofoundation.yokotate.modules.accounts.finder.CreditCardFinder;
import com.kyofoundation.yokotate.modules.fx.dto.payload.FxConversionResult;
import com.kyofoundation.yokotate.modules.fx.service.ExchangeRateService;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.finder.UserFinder;
import com.kyofoundation.yokotate.modules.installments.dto.request.CreateInstallmentPlanRequest;
import com.kyofoundation.yokotate.modules.installments.dto.request.SettleInstallmentItemRequest;
import com.kyofoundation.yokotate.modules.installments.dto.response.InstallmentItemResponse;
import com.kyofoundation.yokotate.modules.installments.dto.response.InstallmentPlanResponse;
import com.kyofoundation.yokotate.modules.installments.entity.InstallmentItem;
import com.kyofoundation.yokotate.modules.installments.entity.InstallmentPlan;
import com.kyofoundation.yokotate.modules.installments.finder.InstallmentFinder;
import com.kyofoundation.yokotate.modules.installments.mapper.InstallmentMapper;
import com.kyofoundation.yokotate.modules.installments.support.InstallmentLifecycleSupport;
import com.kyofoundation.yokotate.modules.installments.validator.InstallmentValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/**
 * Orquestração de parcelamentos universais (Cartão, PIX Parcelado e Boleto) (RF12, RN05).
 */
@Service
@RequiredArgsConstructor
public class InstallmentService {

    private final TenantContext tenantContext;
    private final UserFinder userFinder;
    private final AccountFinder accountFinder;
    private final CreditCardFinder creditCardFinder;
    private final CategoryFinder categoryFinder;
    private final InstallmentFinder installmentFinder;
    private final InstallmentValidator installmentValidator;
    private final InstallmentMapper installmentMapper;
    private final InstallmentLifecycleSupport lifecycleSupport;
    private final ExchangeRateService exchangeRateService;

    @Transactional
    public InstallmentPlanResponse createPlan(CreateInstallmentPlanRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        User user = userFinder.findById(tenantId);
        Account account = accountFinder.findByIdAndTenantId(request.accountId(), tenantId);
        CreditCard card = creditCardFinder.findOptionalByAccountIdAndTenantId(account.getId(), tenantId).orElse(null);
        Category category = categoryFinder.findAccessibleById(request.categoryId(), tenantId);

        installmentValidator.validatePlanCreation(request, account, card);

        Instant fxRefAt = request.purchaseDate().atStartOfDay().toInstant(ZoneOffset.UTC);
        FxConversionResult fx = exchangeRateService.convertToBaseCurrency(
                request.originalTotalCents(),
                account.getCurrency(),
                user.getBaseCurrency(),
                fxRefAt
        );

        InstallmentLifecycleSupport.CreatedPlanBundle created = lifecycleSupport.createPlanAndAllocate(
                request, tenantId, account, card, category, fx
        );
        return installmentMapper.toPlanResponse(created.plan(), created.items());
    }

    @Transactional(readOnly = true)
    public List<InstallmentPlanResponse> listPlans() {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        return installmentFinder.findAllPlansByTenantId(tenantId).stream()
                .map(plan -> installmentMapper.toPlanResponse(
                        plan,
                        installmentFinder.findItemsByPlanIdAndTenantId(plan.getId(), tenantId)
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public InstallmentPlanResponse getPlan(UUID planId) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        InstallmentPlan plan = installmentFinder.findPlanByIdAndTenantId(planId, tenantId);
        List<InstallmentItem> items = installmentFinder.findItemsByPlanIdAndTenantId(planId, tenantId);
        return installmentMapper.toPlanResponse(plan, items);
    }

    @Transactional
    public InstallmentItemResponse settleItem(UUID itemId, SettleInstallmentItemRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        InstallmentItem item = installmentFinder.findItemByIdAndTenantId(itemId, tenantId);
        installmentValidator.validateItemSettlement(item);

        Instant occurredAt = (request != null && request.occurredAt() != null)
                ? request.occurredAt()
                : Instant.now();

        InstallmentItem settled = lifecycleSupport.settleItem(item, occurredAt);
        return installmentMapper.toItemResponse(settled);
    }
}
