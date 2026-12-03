package com.kyofoundation.yokotate.common.security;

import com.kyofoundation.yokotate.common.exception.ForbiddenException;
import com.kyofoundation.yokotate.common.exception.UnauthorizedException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TenantGuardTest {

    private final TenantContext tenantContext = new TenantContext();
    private final TenantGuard tenantGuard = new TenantGuard(tenantContext);

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void devePermitirAcessoQuandoTenantIdCoincideComPrincipalAutenticado() {
        UUID tenantA = UUID.randomUUID();
        authenticateAs(tenantA);

        assertThat(tenantContext.requireCurrentTenantId()).isEqualTo(tenantA);
        tenantGuard.assertOwnership(() -> tenantA);
    }

    @Test
    void deveBloquearAcessoQuandoRecursoPertenceAOutroTenant() {
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        authenticateAs(tenantA);

        assertThatThrownBy(() -> tenantGuard.assertOwnership(() -> tenantB))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void deveRejeitarQuandoNaoExisteUsuarioAutenticadoNoContexto() {
        SecurityContextHolder.clearContext();
        assertThatThrownBy(tenantContext::requireCurrentTenantId)
                .isInstanceOf(UnauthorizedException.class);

        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("anonymous", "none", List.of())
        );
        assertThatThrownBy(tenantContext::requireCurrentTenantId)
                .isInstanceOf(UnauthorizedException.class);
    }

    private void authenticateAs(UUID tenantId) {
        AuthenticatedUserPrincipal principal = new AuthenticatedUserPrincipal(
                tenantId,
                "user@yokotate.test",
                "User Test",
                UUID.randomUUID().toString(),
                Instant.now().plusSeconds(300)
        );
        Jwt jwt = Jwt.withTokenValue("dummy")
                .header("alg", "HS256")
                .subject(tenantId.toString())
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new YokotateAuthenticationToken(principal, jwt, List.of(new SimpleGrantedAuthority("ROLE_USER")))
        );
    }
}
