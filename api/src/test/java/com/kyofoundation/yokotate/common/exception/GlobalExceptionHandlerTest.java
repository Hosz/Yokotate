package com.kyofoundation.yokotate.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void deveRetornarProblemDetailParaExcecoesDeDominioSemVazarInternals() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/accounts");

        ResponseEntity<ProblemDetail> notFound = handler.handleNotFound(
                new ResourceNotFoundException("Conta não encontrada."), request);
        ResponseEntity<ProblemDetail> conflict = handler.handleConflict(
                new ConflictException("Ciclo já aberto."), request);
        ResponseEntity<ProblemDetail> forbidden = handler.handleForbidden(
                new ForbiddenException("Acesso negado ao tenant."), request);
        ResponseEntity<ProblemDetail> rateLimited = handler.handleRateLimit(
                new RateLimitExceededException("Muitas tentativas.", 60), request);
        ResponseEntity<ProblemDetail> dataIntegrity = handler.handleDataIntegrity(
                new DataIntegrityViolationException("ERROR: duplicate key value violates unique constraint uq_secret_internal"),
                request);
        ResponseEntity<ProblemDetail> internal = handler.handleGenericException(
                new IllegalStateException("jdbc:postgresql://internal-host:5432/yokotate secret"),
                request);

        assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(forbidden.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(rateLimited.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(rateLimited.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("60");

        assertThat(dataIntegrity.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(dataIntegrity.getBody()).isNotNull();
        assertThat(dataIntegrity.getBody().getDetail()).doesNotContain("uq_secret_internal");

        assertThat(internal.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(internal.getBody()).isNotNull();
        assertThat(internal.getBody().getDetail())
                .doesNotContain("jdbc:postgresql")
                .doesNotContain("internal-host");
    }
}
