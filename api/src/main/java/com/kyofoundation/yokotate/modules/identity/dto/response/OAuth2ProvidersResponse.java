package com.kyofoundation.yokotate.modules.identity.dto.response;

/**
 * Indica provedores OAuth2 habilitados no ambiente atual para o front-end.
 */
public record OAuth2ProvidersResponse(
        boolean googleEnabled
) {
}
