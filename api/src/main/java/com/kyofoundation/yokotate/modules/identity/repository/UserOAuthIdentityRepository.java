package com.kyofoundation.yokotate.modules.identity.repository;

import com.kyofoundation.yokotate.modules.identity.entity.UserOAuthIdentity;
import com.kyofoundation.yokotate.modules.identity.enums.OAuthProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserOAuthIdentityRepository extends JpaRepository<UserOAuthIdentity, UUID> {

    @Query("SELECT uo FROM UserOAuthIdentity uo JOIN FETCH uo.user WHERE uo.provider = :provider AND uo.providerSubjectId = :subjectId")
    Optional<UserOAuthIdentity> findWithUserByProviderAndProviderSubjectId(
            @Param("provider") OAuthProvider provider,
            @Param("subjectId") String subjectId
    );
}
