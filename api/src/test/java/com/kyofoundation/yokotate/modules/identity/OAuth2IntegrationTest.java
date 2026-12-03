package com.kyofoundation.yokotate.modules.identity;

import com.kyofoundation.yokotate.TestcontainersConfiguration;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.enums.CycleMode;
import com.kyofoundation.yokotate.modules.identity.repository.UserRepository;
import com.kyofoundation.yokotate.modules.identity.service.OAuth2AuthService;
import com.kyofoundation.yokotate.modules.identity.support.OAuth2FailureHandler;
import com.kyofoundation.yokotate.modules.identity.support.OAuth2SuccessHandler;
import com.kyofoundation.yokotate.modules.identity.support.StatelessRedisOAuth2AuthorizationRequestRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.user.OAuth2UserAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class OAuth2IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StatelessRedisOAuth2AuthorizationRequestRepository authorizationRequestRepository;

    @Autowired
    private OAuth2SuccessHandler oAuth2SuccessHandler;

    @Autowired
    private OAuth2FailureHandler oAuth2FailureHandler;

    @Autowired
    private OAuth2AuthService oAuth2AuthService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void deveIniciarFluxoGoogleOAuth2ComPkceStateNonceSemHttpSession() throws Exception {
        mockMvc.perform(get("/api/v1/auth/oauth2/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.googleEnabled").value(true));

        MvcResult result = mockMvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andReturn();

        assertThat(result.getRequest().getSession(false)).isNull();

        String location = result.getResponse().getHeader(HttpHeaders.LOCATION);
        assertThat(location)
                .contains("state=")
                .contains("nonce=")
                .contains("code_challenge=")
                .contains("code_challenge_method=S256");

        Cookie txCookie = result.getResponse().getCookie("yokotate_oauth2_tx");
        assertThat(txCookie).isNotNull();
        assertThat(txCookie.isHttpOnly()).isTrue();
    }

    @Test
    void deveExigirCookieDeVinculoNaValidacaoStatelessOAuth2ParaPrevenirLoginCsrf() {
        MockHttpServletRequest saveReq = new MockHttpServletRequest();
        MockHttpServletResponse saveRes = new MockHttpServletResponse();

        String state = "state-" + UUID.randomUUID();
        OAuth2AuthorizationRequest authReq = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
                .clientId("test-google-client-id")
                .redirectUri("http://localhost:8080/login/oauth2/code/google")
                .scopes(java.util.Set.of("openid", "profile", "email"))
                .state(state)
                .additionalParameters(Map.of("nonce", "nonce-hash", "code_challenge", "abc"))
                .attributes(Map.of("registration_id", "google", "code_verifier", "verifier-xyz"))
                .build();

        authorizationRequestRepository.saveAuthorizationRequest(authReq, saveReq, saveRes);
        Cookie txCookie = saveRes.getCookie("yokotate_oauth2_tx");
        assertThat(txCookie).isNotNull();

        // Sem cookie -> bloqueado (anti-Login-CSRF)
        MockHttpServletRequest attackReq = new MockHttpServletRequest();
        attackReq.setParameter("state", state);
        assertThat(authorizationRequestRepository.loadAuthorizationRequest(attackReq)).isNull();

        // Com cookie válido -> carrega e consome de uso único
        MockHttpServletRequest validReq = new MockHttpServletRequest();
        validReq.setParameter("state", state);
        validReq.setCookies(txCookie);
        MockHttpServletResponse validRes = new MockHttpServletResponse();

        OAuth2AuthorizationRequest restored = authorizationRequestRepository.removeAuthorizationRequest(validReq, validRes);
        assertThat(restored).isNotNull();
        assertThat(restored.getState()).isEqualTo(state);
        assertThat((String) restored.getAttribute("code_verifier")).isEqualTo("verifier-xyz");

        // Replay do mesmo state -> rejeitado
        assertThat(authorizationRequestRepository.removeAuthorizationRequest(validReq, validRes)).isNull();
    }

    @Test
    void deveProvisionarUsuarioGoogleComCodigoTemporarioDeUsoUnicoEBloquearEmailNaoVerificadoOuConflito() throws Exception {
        // 1. E-mail não verificado deve ser rejeitado
        String unverifiedSub = "google-sub-" + UUID.randomUUID();
        String unverifiedEmail = "unverified." + UUID.randomUUID() + "@yokotate.test";
        MockHttpServletResponse unverifiedRes = invokeSuccessHandler(unverifiedSub, unverifiedEmail, false, "Unverified");
        assertThat(unverifiedRes.getRedirectedUrl()).contains("oauth_error=oauth2_rejected");
        assertThat(userRepository.findByEmail(unverifiedEmail)).isEmpty();

        // 2. Account Takeover Prevention: conta local existente não é fundida automaticamente
        String localEmail = "local." + UUID.randomUUID() + "@yokotate.test";
        userRepository.save(User.builder()
                .email(localEmail)
                .passwordHash("$argon2id$v=19$m=16384,t=2,p=1$fake$hash")
                .displayName("Local User")
                .baseCurrency("BRL")
                .preferredCycleMode(CycleMode.CALENDAR_MONTH)
                .expectedMonthlyIncomeCents(0L)
                .autoApproveEnabled(false)
                .timezone("America/Sao_Paulo")
                .build());

        MockHttpServletResponse conflictRes = invokeSuccessHandler(
                "google-sub-" + UUID.randomUUID(),
                localEmail,
                true,
                "Attacker"
        );
        assertThat(conflictRes.getRedirectedUrl()).contains("oauth_error=account_conflict");

        // 3. Fluxo válido: cria usuário sem expor JWT/Refresh na URL e troca código de uso único
        String validSub = "google-sub-" + UUID.randomUUID();
        String validEmail = "google." + UUID.randomUUID() + "@yokotate.test";
        MockHttpServletResponse successRes = invokeSuccessHandler(validSub, validEmail, true, "Kenji Tanaka");
        String redirectUrl = successRes.getRedirectedUrl();
        assertThat(redirectUrl)
                .isNotNull()
                .startsWith("http://localhost:5173/auth/callback?oauth_code=")
                .doesNotContain("eyJ");

        String oneTimeCode = redirectUrl.substring(redirectUrl.indexOf("oauth_code=") + "oauth_code=".length());
        String ip = "203.0.113.20";

        mockMvc.perform(post("/api/v1/auth/oauth2/exchange")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s"
                                }
                                """.formatted(oneTimeCode)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(validEmail))
                .andExpect(jsonPath("$.user.displayName").value("Kenji Tanaka"))
                .andExpect(header().exists(HttpHeaders.SET_COOKIE));

        // Replay do código temporário deve falhar (uso estritamente único)
        mockMvc.perform(post("/api/v1/auth/oauth2/exchange")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s"
                                }
                                """.formatted(oneTimeCode)))
                .andExpect(status().isUnauthorized());

        // Novo login com o mesmo (GOOGLE, sub) reutiliza o mesmo usuário
        User secondResolution = oAuth2AuthService.resolveOrProvisionGoogleUser(
                validSub,
                validEmail,
                true,
                "Kenji Tanaka"
        );
        User persisted = userRepository.findByEmail(validEmail).orElseThrow();
        assertThat(secondResolution.getId()).isEqualTo(persisted.getId());
    }

    @Test
    void deveRedirecionarFalhaOAuth2ComCodigoGenericoSemVazarDetalhes() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        oAuth2FailureHandler.onAuthenticationFailure(
                request,
                response,
                new BadCredentialsException("invalid_grant_secret_internal_details")
        );

        assertThat(response.getRedirectedUrl())
                .isEqualTo("http://localhost:5173/auth/callback?oauth_error=oauth2_failed");
    }

    private MockHttpServletResponse invokeSuccessHandler(
            String sub,
            String email,
            boolean emailVerified,
            String name
    ) throws Exception {
        Map<String, Object> claims = Map.of(
                "sub", sub,
                "email", email,
                "email_verified", emailVerified,
                "name", name
        );
        OidcIdToken idToken = new OidcIdToken(
                "oidc-id-token-value",
                Instant.now(),
                Instant.now().plusSeconds(300),
                claims
        );
        DefaultOidcUser oidcUser = new DefaultOidcUser(
                List.of(new OAuth2UserAuthority(claims)),
                idToken,
                "sub"
        );
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        oAuth2SuccessHandler.onAuthenticationSuccess(
                request,
                response,
                new TestingAuthenticationToken(oidcUser, null, oidcUser.getAuthorities())
        );
        return response;
    }
}
