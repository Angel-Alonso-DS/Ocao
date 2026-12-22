package dev.alonso.ocao.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class ApiKeyHasher {

    private ApiKeyHasher() {}

    /**
     * Devuelve el hash SHA-256 en hexadecimal minúsculas (64 chars).
     * @param plaintextApiKey  ej. "sk-ocao-abc123..."
     */
    public static String hash(String plaintextApiKey) {
        try {
            byte[] digest = MessageDigest
                    .getInstance("SHA-256")
                    .digest(plaintextApiKey.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

}