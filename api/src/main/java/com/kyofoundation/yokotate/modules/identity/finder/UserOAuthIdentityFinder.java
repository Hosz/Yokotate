package com.kyofoundation.yokotate.modules.identity.finder;

import com.kyofoundation.yokotate.modules.identity.entity.UserOAuthIdentity;
import com.kyofoundation.yokotate.modules.identity.enums.OAuthProvider;
import com.kyofoundation.yokotate.modules.identity.repository.UserOAuthIdentityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Finder dedicado para resolução de identidades sociais OAuth2 pelo par imutável (provider, sub).
 */
@Component
@RequiredArgsConstructor
public class UserOAuthIdentityFinder {

    private final UserOAuthIdentityRepository userOAuthIdentityRepository;

    public Optional<UserOAuthIdentity> findWithUser(OAuthProvider provider, String providerSubjectId) {
        return userOAuthIdentityRepository.findWithUserByProviderAndProviderSubjectId(provider, providerSubjectId);
    }
}
