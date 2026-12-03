package com.kyofoundation.yokotate.modules.identity.support;

import com.kyofoundation.yokotate.common.config.OAuth2AppProperties;
import com.kyofoundation.yokotate.common.exception.ConflictException;
import com.kyofoundation.yokotate.common.exception.ForbiddenException;
import com.kyofoundation.yokotate.common.exception.UnauthorizedException;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.service.OAuth2AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

/**
 * Handler pós-autenticação Google OAuth2/OIDC: valida email_verified=true, resolve conta
 * por (GOOGLE, sub) e redireciona com código temporário de troca de uso único (nunca JWT na URL).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final OAuth2AuthService oAuth2AuthService;
    private final OAuth2ExchangeCodeSupport oAuth2ExchangeCodeSupport;
    private final OAuth2AppProperties oAuth2AppProperties;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException {
        Object principal = authentication.getPrincipal();
        String subjectId = null;
        String email = null;
        Boolean emailVerified = Boolean.FALSE;
        String displayName = null;

        if (principal instanceof OidcUser oidcUser) {
            subjectId = oidcUser.getSubject();
            email = oidcUser.getEmail();
            emailVerified = oidcUser.getEmailVerified();
            displayName = oidcUser.getFullName();
        } else if (principal instanceof OAuth2User oauth2User) {
            subjectId = oauth2User.getAttribute("sub");
            email = oauth2User.getAttribute("email");
            Object verifiedAttr = oauth2User.getAttribute("email_verified");
            emailVerified = verifiedAttr instanceof Boolean boolVal
                    ? boolVal
                    : Boolean.parseBoolean(String.valueOf(verifiedAttr));
            displayName = oauth2User.getAttribute("name");
        }

        try {
            User user = oAuth2AuthService.resolveOrProvisionGoogleUser(subjectId, email, emailVerified, displayName);
            String oneTimeCode = oAuth2ExchangeCodeSupport.issueOneTimeCode(user.getId());
            String redirectTarget = UriComponentsBuilder
                    .fromUriString(oAuth2AppProperties.frontendCallbackUri())
                    .queryParam("oauth_code", oneTimeCode)
                    .build()
                    .toUriString();
            response.sendRedirect(redirectTarget);
        } catch (ConflictException ex) {
            log.warn("Bloqueio de auto-fusão OAuth2 por e-mail já existente.");
            redirectWithError(response, "account_conflict");
        } catch (UnauthorizedException | ForbiddenException ex) {
            log.warn("Autenticação Google OAuth2 rejeitada na validação de conta.");
            redirectWithError(response, "oauth2_rejected");
        }
    }

    private void redirectWithError(HttpServletResponse response, String errorCode) throws IOException {
        String redirectTarget = UriComponentsBuilder
                .fromUriString(oAuth2AppProperties.frontendCallbackUri())
                .queryParam("oauth_error", errorCode)
                .build()
                .toUriString();
        response.sendRedirect(redirectTarget);
    }
}
