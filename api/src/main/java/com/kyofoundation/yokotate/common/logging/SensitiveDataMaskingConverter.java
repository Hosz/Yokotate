package com.kyofoundation.yokotate.common.logging;

import ch.qos.logback.classic.pattern.ClassicConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Conversor Logback para mascarar automaticamente tokens, senhas, segredos
 * e credenciais bancárias antes da escrita em logs.
 */
public class SensitiveDataMaskingConverter extends ClassicConverter {

    private static final String REDACTED = "***REDACTED***";

    private static final Pattern JWT_PATTERN =
            Pattern.compile("\\beyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\b");

    private static final Pattern KEY_VALUE_SECRET_PATTERN = Pattern.compile(
            "(?i)(['\"]?(?:password|senha|passwordHash|senhaHash|secret|jwtSecret|refreshToken|accessToken|idToken|token|authorization|api[-_]?key|encryptedCredentials|encrypted_credentials|clientSecret|client_secret|inviteCode|cpf)['\"]?\\s*[:=]\\s*)(?:\"[^\"]{1,512}\"|'[^']{1,512}'|(?:Bearer|Basic)\\s+[^\\s,;}\\]]{1,512}|[^\\s,;}\\]]{1,512})"
    );

    private static final Pattern BEARER_OR_BASIC_PATTERN =
            Pattern.compile("(?i)\\b(Bearer|Basic)\\s+(?!\\*\\*\\*REDACTED\\*\\*\\*)[A-Za-z0-9._~+/=-]{8,}");

    @Override
    public String convert(ILoggingEvent event) {
        return mask(event.getFormattedMessage());
    }

    public static String mask(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        String sanitized = JWT_PATTERN.matcher(input).replaceAll("***JWT_REDACTED***");

        Matcher kvMatcher = KEY_VALUE_SECRET_PATTERN.matcher(sanitized);
        StringBuilder sb = new StringBuilder();
        while (kvMatcher.find()) {
            String prefix = kvMatcher.group(1);
            String replacement = Matcher.quoteReplacement(prefix + REDACTED);
            kvMatcher.appendReplacement(sb, replacement);
        }
        kvMatcher.appendTail(sb);

        return BEARER_OR_BASIC_PATTERN.matcher(sb.toString()).replaceAll("$1 " + REDACTED);
    }
}
