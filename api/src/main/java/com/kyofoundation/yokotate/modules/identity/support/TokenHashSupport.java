package com.kyofoundation.yokotate.modules.identity.support;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Geração CSPRNG de tokens opacos de alta entropia e cálculo determinístico de hash SHA-256.
 */
@Component
public class TokenHashSupport {

    private static final int OPAQUE_TOKEN_BYTES = 32;
    private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final HexFormat HEX_FORMAT = HexFormat.of();

    private final SecureRandom secureRandom = new SecureRandom();

    public String generateOpaqueToken() {
        byte[] randomBytes = new byte[OPAQUE_TOKEN_BYTES];
        secureRandom.nextBytes(randomBytes);
        return BASE64_URL_ENCODER.encodeToString(randomBytes);
    }

    public String sha256Hex(String rawValue) {
        if (rawValue == null) {
            throw new IllegalArgumentException("Valor não pode ser nulo para cálculo SHA-256.");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawValue.getBytes(StandardCharsets.UTF_8));
            return HEX_FORMAT.formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponível na JVM.", ex);
        }
    }
}
