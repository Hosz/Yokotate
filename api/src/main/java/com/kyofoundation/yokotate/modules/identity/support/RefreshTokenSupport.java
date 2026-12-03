package com.kyofoundation.yokotate.modules.identity.support;

import com.kyofoundation.yokotate.common.config.JwtProperties;
import com.kyofoundation.yokotate.common.exception.UnauthorizedException;
import com.kyofoundation.yokotate.modules.identity.dto.payload.AuthSessionResult;
import com.kyofoundation.yokotate.modules.identity.entity.RefreshToken;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.finder.RefreshTokenFinder;
import com.kyofoundation.yokotate.modules.identity.mapper.AuthMapper;
import com.kyofoundation.yokotate.modules.identity.repository.RefreshTokenRepository;
import com.kyofoundation.yokotate.modules.identity.validator.AuthValidator;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Gerencia emissão, rotação com bloqueio pessimista, detecção de reuso por family_id
 * e revogação de Refresh Tokens (RF01).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenSupport {

    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenFinder refreshTokenFinder;
    private final AuthValidator authValidator;
    private final AuthMapper authMapper;
    private final TokenHashSupport tokenHashSupport;
    private final JwtService jwtService;
    private final RefreshCookieSupport refreshCookieSupport;
    private final JwtProperties jwtProperties;

    @Transactional
    public AuthSessionResult issueNewSession(User user, HttpServletRequest request) {
        String rawRefreshToken = tokenHashSupport.generateOpaqueToken();
        String tokenHash = tokenHashSupport.sha256Hex(rawRefreshToken);
        UUID familyId = UUID.randomUUID();
        Instant expiresAt = Instant.now().plusSeconds(jwtProperties.refreshExpirationSeconds());

        RefreshToken refreshToken = authMapper.toRefreshToken(user, tokenHash, familyId, expiresAt);
        refreshTokenRepository.save(refreshToken);

        JwtService.IssuedAccessToken issued = jwtService.issueAccessToken(user);
        ResponseCookie refreshCookie = refreshCookieSupport.buildRefreshCookie(rawRefreshToken, request);
        return new AuthSessionResult(
                authMapper.toAuthResponse(issued.token(), issued.expiresInSeconds(), user),
                refreshCookie
        );
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthSessionResult rotateSession(String rawRefreshToken, HttpServletRequest request) {
        authValidator.validateRefreshTokenCookiePresence(rawRefreshToken);

        String tokenHash = tokenHashSupport.sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenFinder.findByTokenHashForUpdate(tokenHash);
        Instant now = Instant.now();
        User user = existing.getUser();

        if (authValidator.isRefreshTokenReused(existing)) {
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            jwtService.revokeAllUserAccessTokens(user.getId());
            log.warn("Reuso de Refresh Token detectado; família {} revogada integralmente.", existing.getFamilyId());
            throw new UnauthorizedException("Sessão revogada por segurança. Faça login novamente.");
        }

        if (authValidator.isRefreshTokenExpiredOrUserInactive(existing, user, now)) {
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("Sessão expirada ou indisponível.");
        }

        String newRawToken = tokenHashSupport.generateOpaqueToken();
        String newTokenHash = tokenHashSupport.sha256Hex(newRawToken);
        Instant newExpiresAt = now.plusSeconds(jwtProperties.refreshExpirationSeconds());

        RefreshToken rotated = refreshTokenRepository.save(
                authMapper.toRefreshToken(user, newTokenHash, existing.getFamilyId(), newExpiresAt)
        );
        existing.setRevokedAt(now);
        existing.setReplacedByTokenId(rotated.getId());
        refreshTokenRepository.save(existing);

        JwtService.IssuedAccessToken issued = jwtService.issueAccessToken(user);
        ResponseCookie refreshCookie = refreshCookieSupport.buildRefreshCookie(newRawToken, request);
        return new AuthSessionResult(
                authMapper.toAuthResponse(issued.token(), issued.expiresInSeconds(), user),
                refreshCookie
        );
    }

    @Transactional
    public ResponseCookie revokeSession(
            String rawRefreshToken,
            String authorizationHeader,
            HttpServletRequest request
    ) {
        jwtService.blacklistAccessTokenIfValid(authorizationHeader);

        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            String tokenHash = tokenHashSupport.sha256Hex(rawRefreshToken);
            Instant now = Instant.now();
            refreshTokenFinder.findOptionalByTokenHash(tokenHash)
                    .ifPresent(token -> refreshTokenRepository.revokeFamily(token.getFamilyId(), now));
        }

        return refreshCookieSupport.buildClearRefreshCookie(request);
    }

    @Transactional
    public void revokeAllUserSessions(UUID userId) {
        refreshTokenRepository.revokeAllByUserId(userId, Instant.now());
        jwtService.revokeAllUserAccessTokens(userId);
    }
}
