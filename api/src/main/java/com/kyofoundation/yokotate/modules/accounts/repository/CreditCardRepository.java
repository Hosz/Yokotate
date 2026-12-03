package com.kyofoundation.yokotate.modules.accounts.repository;

import com.kyofoundation.yokotate.modules.accounts.entity.CreditCard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CreditCardRepository extends JpaRepository<CreditCard, UUID> {

    Optional<CreditCard> findByAccountIdAndTenantId(UUID accountId, UUID tenantId);

    List<CreditCard> findAllByTenantId(UUID tenantId);
}
