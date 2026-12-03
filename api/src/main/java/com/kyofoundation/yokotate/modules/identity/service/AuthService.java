package com.kyofoundation.yokotate.modules.identity.service;

import com.kyofoundation.yokotate.common.security.OriginCsrfValidator;
import com.kyofoundation.yokotate.modules.identity.dto.payload.AuthSessionResult;
import com.kyofoundation.yokotate.modules.identity.dto.request.LoginRequest;
import com.kyofoundation.yokotate.modules.identity.dto.request.RegisterRequest;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.finder.UserFinder;
import com.kyofoundation.yokotate.modules.identity.mapper.UserMapper;
import com.kyofoundation.yokotate.modules.identity.repository.UserRepository;
import com.kyofoundation.yokotate.modules.identity.support.AuthRateLimitSupport;
import com.kyofoundation.yokotate.modules.identity.support.RefreshTokenSupport;
import com.kyofoundation.yokotate.modules.identity.support.UserRegisteredEvent;
import com.kyofoundation.yokotate.modules.identity.validator.AuthValidator;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orquestração pura do fluxo de autenticação local, rotação de refresh token e logout (RF01).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final UserFinder userFinder;
    private final AuthValidator authValidator;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenSupport refreshTokenSupport;
    private final AuthRateLimitSupport authRateLimitSupport;
    private final OriginCsrfValidator originCsrfValidator;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public AuthSessionResult register(RegisterRequest request, HttpServletRequest httpRequest) {
        authRateLimitSupport.checkRegisterLimit(httpRequest);
        String normalizedEmail = authValidator.normalizeEmail(request.email());
        authValidator.validateRegistration(request, normalizedEmail);

        String baseCurrency = authValidator.resolveCurrency(request.baseCurrency());
        String timezone = authValidator.resolveTimezone(request.timezone());
        String encodedPassword = passwordEncoder.encode(request.password());

        User user = userMapper.toNewLocalUser(request, normalizedEmail, encodedPassword, baseCurrency, timezone);
        User savedUser = userRepository.save(user);

        eventPublisher.publishEvent(new UserRegisteredEvent(
                savedUser.getId(),
                savedUser.getBaseCurrency(),
                savedUser.getTimezone()
        ));

        log.info("Novo usuário registrado com sucesso: userId={}", savedUser.getId());
        return refreshTokenSupport.issueNewSession(savedUser, httpRequest);
    }

    @Transactional
    public AuthSessionResult login(LoginRequest request, HttpServletRequest httpRequest) {
        String normalizedEmail = authValidator.normalizeEmail(request.email());
        authRateLimitSupport.checkLoginLimit(httpRequest, normalizedEmail);

        User user = authValidator.verifyAndResolveLoginUser(
                userFinder.findOptionalByEmail(normalizedEmail),
                request.password()
        );

        log.info("Login autenticado com sucesso: userId={}", user.getId());
        return refreshTokenSupport.issueNewSession(user, httpRequest);
    }

    public AuthSessionResult refresh(String rawRefreshToken, HttpServletRequest httpRequest) {
        originCsrfValidator.validateSameOriginRequest(httpRequest);
        authRateLimitSupport.checkRefreshLimit(httpRequest);
        return refreshTokenSupport.rotateSession(rawRefreshToken, httpRequest);
    }

    public ResponseCookie logout(
            String rawRefreshToken,
            String authorizationHeader,
            HttpServletRequest httpRequest
    ) {
        originCsrfValidator.validateSameOriginRequest(httpRequest);
        return refreshTokenSupport.revokeSession(rawRefreshToken, authorizationHeader, httpRequest);
    }
}
