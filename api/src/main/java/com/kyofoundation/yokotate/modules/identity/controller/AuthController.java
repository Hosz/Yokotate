package com.kyofoundation.yokotate.modules.identity.controller;

import com.kyofoundation.yokotate.modules.identity.dto.payload.AuthSessionResult;
import com.kyofoundation.yokotate.modules.identity.dto.request.LoginRequest;
import com.kyofoundation.yokotate.modules.identity.dto.request.OAuth2ExchangeRequest;
import com.kyofoundation.yokotate.modules.identity.dto.request.RegisterRequest;
import com.kyofoundation.yokotate.modules.identity.dto.response.AuthResponse;
import com.kyofoundation.yokotate.modules.identity.dto.response.OAuth2ProvidersResponse;
import com.kyofoundation.yokotate.modules.identity.service.AuthService;
import com.kyofoundation.yokotate.modules.identity.service.OAuth2AuthService;
import com.kyofoundation.yokotate.modules.identity.support.RefreshCookieSupport;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller enxuto de autenticação híbrida (e-mail/senha, refresh rotation, logout e OAuth2).
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final OAuth2AuthService oAuth2AuthService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthSessionResult session = authService.register(request, httpRequest);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, session.refreshCookie().toString())
                .body(session.response());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthSessionResult session = authService.login(request, httpRequest);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, session.refreshCookie().toString())
                .body(session.response());
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = RefreshCookieSupport.REFRESH_COOKIE_NAME, required = false) String rawRefreshToken,
            HttpServletRequest httpRequest
    ) {
        AuthSessionResult session = authService.refresh(rawRefreshToken, httpRequest);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, session.refreshCookie().toString())
                .body(session.response());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = RefreshCookieSupport.REFRESH_COOKIE_NAME, required = false) String rawRefreshToken,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader,
            HttpServletRequest httpRequest
    ) {
        ResponseCookie clearCookie = authService.logout(rawRefreshToken, authorizationHeader, httpRequest);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearCookie.toString())
                .build();
    }

    @PostMapping("/oauth2/exchange")
    public ResponseEntity<AuthResponse> exchangeOAuth2Code(
            @Valid @RequestBody OAuth2ExchangeRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthSessionResult session = oAuth2AuthService.exchangeCodeForSession(request.code(), httpRequest);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, session.refreshCookie().toString())
                .body(session.response());
    }

    @GetMapping("/oauth2/providers")
    public ResponseEntity<OAuth2ProvidersResponse> getOAuth2Providers() {
        return ResponseEntity.ok(oAuth2AuthService.getAvailableProviders());
    }
}
