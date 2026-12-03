package com.kyofoundation.yokotate.modules.identity.service;

import com.kyofoundation.yokotate.modules.identity.dto.payload.AuthSessionResult;
import com.kyofoundation.yokotate.modules.identity.dto.response.OAuth2ProvidersResponse;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.entity.UserOAuthIdentity;
import com.kyofoundation.yokotate.modules.identity.enums.OAuthProvider;
import com.kyofoundation.yokotate.modules.identity.finder.UserFinder;
import com.kyofoundation.yokotate.modules.identity.finder.UserOAuthIdentityFinder;
import com.kyofoundation.yokotate.modules.identity.mapper.AuthMapper;
import com.kyofoundation.yokotate.modules.identity.mapper.UserMapper;
import com.kyofoundation.yokotate.modules.identity.repository.UserOAuthIdentityRepository;
import com.kyofoundation.yokotate.modules.identity.repository.UserRepository;
import com.kyofoundation.yokotate.modules.identity.support.AuthRateLimitSupport;
import com.kyofoundation.yokotate.modules.identity.support.OAuth2ExchangeCodeSupport;
import com.kyofoundation.yokotate.modules.identity.support.RefreshTokenSupport;
import com.kyofoundation.yokotate.modules.identity.support.UserRegisteredEvent;
import com.kyofoundation.yokotate.modules.identity.validator.OAuth2UserProvisioningValidator;
import com.kyofoundation.yokotate.modules.identity.validator.UserProfileValidator;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Orquestração de vínculo seguro (GOOGLE, sub) e troca de código temporário OAuth2 (RF01).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OAuth2AuthService {

    private final UserOAuthIdentityFinder userOAuthIdentityFinder;
    private final UserOAuthIdentityRepository userOAuthIdentityRepository;
    private final UserRepository userRepository;
    private final UserFinder userFinder;
    private final OAuth2UserProvisioningValidator oAuth2Validator;
    private final UserProfileValidator userProfileValidator;
    private final UserMapper userMapper;
    private final AuthMapper authMapper;
    private final OAuth2ExchangeCodeSupport oAuth2ExchangeCodeSupport;
    private final AuthRateLimitSupport authRateLimitSupport;
    private final RefreshTokenSupport refreshTokenSupport;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectProvider<ClientRegistrationRepository> clientRegistrationRepositoryProvider;

    @Transactional
    public User resolveOrProvisionGoogleUser(
            String providerSubjectId,
            String email,
            Boolean emailVerified,
            String displayName
    ) {
        String normalizedEmail = oAuth2Validator.validateAndNormalizeClaims(providerSubjectId, email, emailVerified);

        Optional<UserOAuthIdentity> existingIdentity =
                userOAuthIdentityFinder.findWithUser(OAuthProvider.GOOGLE, providerSubjectId);

        if (existingIdentity.isPresent()) {
            UserOAuthIdentity identity = existingIdentity.get();
            User linkedUser = identity.getUser();
            oAuth2Validator.validateExistingLinkedUser(linkedUser);
            identity.setProviderEmail(normalizedEmail);
            userOAuthIdentityRepository.save(identity);
            return linkedUser;
        }

        oAuth2Validator.validateNoUnverifiedAccountMerge(normalizedEmail);

        User newUser = userRepository.save(userMapper.toNewOAuthUser(normalizedEmail, displayName));
        userOAuthIdentityRepository.save(
                userMapper.toOAuthIdentity(newUser, OAuthProvider.GOOGLE, providerSubjectId, normalizedEmail)
        );

        eventPublisher.publishEvent(new UserRegisteredEvent(
                newUser.getId(),
                newUser.getBaseCurrency(),
                newUser.getTimezone()
        ));

        log.info("Novo usuário criado via Google OAuth2: userId={}", newUser.getId());
        return newUser;
    }

    @Transactional
    public AuthSessionResult exchangeCodeForSession(String rawCode, HttpServletRequest request) {
        authRateLimitSupport.checkOAuth2ExchangeLimit(request);
        UUID userId = oAuth2ExchangeCodeSupport.consumeOneTimeCode(rawCode);
        User user = userFinder.findById(userId);
        userProfileValidator.validateActiveUser(user);
        return refreshTokenSupport.issueNewSession(user, request);
    }

    public OAuth2ProvidersResponse getAvailableProviders() {
        ClientRegistrationRepository repo = clientRegistrationRepositoryProvider.getIfAvailable();
        boolean googleEnabled = repo != null && repo.findByRegistrationId("google") != null;
        return authMapper.toProvidersResponse(googleEnabled);
    }
}
