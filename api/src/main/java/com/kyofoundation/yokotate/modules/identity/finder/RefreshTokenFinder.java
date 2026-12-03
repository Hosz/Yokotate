package com.kyofoundation.yokotate.modules.identity.finder;

import com.kyofoundation.yokotate.common.exception.UnauthorizedException;
import com.kyofoundation.yokotate.modules.identity.entity.RefreshToken;
import com.kyofoundation.yokotate.modules.identity.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Finder dedicado para busca segura de refresh tokens pelo hash SHA-256.
 */
@Component
@RequiredArgsConstructor
public class RefreshTokenFinder {

    private final RefreshTokenRepository refreshTokenRepository;

    public RefreshToken findByTokenHashForUpdate(String tokenHash) {
        return refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Sessão expirada ou inválida."));
    }

    public Optional<RefreshToken> findOptionalByTokenHash(String tokenHash) {
        return refreshTokenRepository.findByTokenHash(tokenHash);
    }
}
