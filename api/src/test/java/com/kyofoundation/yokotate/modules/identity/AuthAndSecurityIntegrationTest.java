package com.kyofoundation.yokotate.modules.identity;

import com.kyofoundation.yokotate.TestcontainersConfiguration;
import com.kyofoundation.yokotate.modules.identity.entity.RefreshToken;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.repository.RefreshTokenRepository;
import com.kyofoundation.yokotate.modules.identity.repository.UserRepository;
import com.kyofoundation.yokotate.modules.identity.support.RefreshCookieSupport;
import com.kyofoundation.yokotate.modules.identity.support.TokenHashSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class AuthAndSecurityIntegrationTest {

    private static final String ALLOWED_ORIGIN = "http://localhost:5173";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private TokenHashSupport tokenHashSupport;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    void deveRegistrarAutenticarAtualizarPerfilERevogarSessaoNoLogout() throws Exception {
        String email = "alice." + UUID.randomUUID() + "@yokotate.test";
        String ip = "203.0.113.10";

        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "YokotateStrong#2026",
                                  "displayName": "Alice",
                                  "timezone": "America/Sao_Paulo",
                                  "baseCurrency": "BRL"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.displayName").value("Alice"))
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andReturn();

        String registerSetCookie = registerResult.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(registerSetCookie)
                .contains(RefreshCookieSupport.REFRESH_COOKIE_NAME + "=")
                .contains("HttpOnly")
                .contains("SameSite=Strict")
                .contains("Path=/api/v1/auth");

        User persisted = userRepository.findByEmail(email).orElseThrow();
        assertThat(persisted.getPasswordHash()).startsWith("$argon2");

        // Cadastro duplicado retorna 409 genérico anti-enumeração
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "YokotateStrong#2026",
                                  "displayName": "Alice Clone"
                                }
                                """.formatted(email)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Não foi possível concluir o cadastro com os dados informados."));

        // Login retorna nova sessão
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "YokotateStrong#2026"
                                }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        JsonNode loginBody = jsonMapper.readTree(loginResult.getResponse().getContentAsString());
        String accessToken = loginBody.get("accessToken").asString();
        Cookie refreshCookie = loginResult.getResponse().getCookie(RefreshCookieSupport.REFRESH_COOKIE_NAME);
        assertThat(refreshCookie).isNotNull();

        // Perfil acessível apenas com Bearer válido e isolado no tenant autenticado
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(persisted.getId().toString()))
                .andExpect(jsonPath("$.email").value(email));

        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "displayName": "Alice Updated",
                                  "expectedMonthlyIncomeCents": 1250000,
                                  "autoApproveEnabled": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Alice Updated"))
                .andExpect(jsonPath("$.expectedMonthlyIncomeCents").value(1250000))
                .andExpect(jsonPath("$.autoApproveEnabled").value(true));

        // Logout revoga refresh token no PostgreSQL e coloca jti do JWT em blacklist no Redis
        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .cookie(refreshCookie))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("Max-Age=0")));

        // Access token ainda dentro da validade temporal deve ser bloqueado imediatamente após logout
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isUnauthorized());

        // Refresh token revogado no logout não pode renovar sessão
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .cookie(refreshCookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveDetectarReusoDeRefreshTokenERevogarTodaAFamiliaEPersistirNoBanco() throws Exception {
        String email = "bob." + UUID.randomUUID() + "@yokotate.test";
        String ip = "203.0.113.11";

        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "YokotateStrong#2026",
                                  "displayName": "Bob"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();

        Cookie initialCookie = registerResult.getResponse().getCookie(RefreshCookieSupport.REFRESH_COOKIE_NAME);
        assertThat(initialCookie).isNotNull();

        // 1ª rotação legítima
        MvcResult firstRefresh = mockMvc.perform(post("/api/v1/auth/refresh")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .cookie(initialCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        Cookie rotatedCookie = firstRefresh.getResponse().getCookie(RefreshCookieSupport.REFRESH_COOKIE_NAME);
        assertThat(rotatedCookie).isNotNull();
        assertThat(rotatedCookie.getValue()).isNotEqualTo(initialCookie.getValue());

        // Atacante tenta reutilizar o token antigo já rotacionado
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .cookie(initialCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Sessão revogada por segurança. Faça login novamente."));

        // Toda a família deve estar revogada e persistida no PostgreSQL (sem rollback!)
        RefreshToken initialEntity = refreshTokenRepository
                .findByTokenHash(tokenHashSupport.sha256Hex(initialCookie.getValue()))
                .orElseThrow();
        List<RefreshToken> familyTokens = refreshTokenRepository.findAllByFamilyId(initialEntity.getFamilyId());
        assertThat(familyTokens).hasSize(2);
        assertThat(familyTokens).allSatisfy(token -> assertThat(token.getRevokedAt()).isNotNull());

        // Até o token rotacionado legítimo foi invalidado após detecção de roubo
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .cookie(rotatedCookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveBloquearRefreshELogoutSemOriginAutorizadoParaPrevenirCsrf() throws Exception {
        String ip = "203.0.113.12";

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        }))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .header(HttpHeaders.ORIGIN, "https://atacante.evil.com"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .header(HttpHeaders.ORIGIN, "https://atacante.evil.com"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveAplicarAntiEnumeracaoELimiteDeTentativasNoRedis() throws Exception {
        String nonexistentEmail = "naoexiste." + UUID.randomUUID() + "@yokotate.test";
        String ip = "203.0.113.13";

        // 8 tentativas falhas (limite de identidade configurado é 8) retornam sempre mensagem genérica
        for (int i = 0; i < 8; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .with(req -> {
                                req.setRemoteAddr(ip);
                                return req;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "email": "%s",
                                      "password": "WrongPassword#123"
                                    }
                                    """.formatted(nonexistentEmail)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value("Credenciais inválidas."));
        }

        // 9ª tentativa aciona rate limit 429 com Retry-After
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "WrongPassword#123"
                                }
                                """.formatted(nonexistentEmail)))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER));
    }

    @Test
    void deveRejeitarJwtComAlgNoneAssinaturaAdulteradaOuAudienceInvalida() throws Exception {
        // 1. alg=none forjado
        String headerNone = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payloadNone = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(("{\"sub\":\"" + UUID.randomUUID() + "\"}").getBytes(StandardCharsets.UTF_8));
        String forgedAlgNoneJwt = headerNone + "." + payloadNone + ".";

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + forgedAlgNoneJwt))
                .andExpect(status().isUnauthorized());

        // 2. JWT assinado porém com audience inválida
        Instant now = Instant.now();
        String wrongAudJwt = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder()
                        .issuer("https://api.yokotate.test")
                        .audience(List.of("outro-servico-externo"))
                        .subject(UUID.randomUUID().toString())
                        .id(UUID.randomUUID().toString())
                        .issuedAt(now)
                        .notBefore(now)
                        .expiresAt(now.plusSeconds(300))
                        .build()
        )).getTokenValue();

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wrongAudJwt))
                .andExpect(status().isUnauthorized());

        // 3. JWT com assinatura adulterada
        String tamperedJwt = wrongAudJwt.substring(0, wrongAudJwt.length() - 4) + "AAAA";
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tamperedJwt))
                .andExpect(status().isUnauthorized());
    }
}
