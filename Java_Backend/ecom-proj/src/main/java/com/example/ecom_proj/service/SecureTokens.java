package com.example.ecom_proj.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** Unguessable cart tokens and order numbers. With no logins, knowing one is what gives access to the cart or order. */
final class SecureTokens {

    private static final SecureRandom RANDOM = new SecureRandom();
    /** No 0/O, 1/I/L or U, so an order number can be read out over the phone. */
    private static final String READABLE = "23456789ABCDEFGHJKMNPQRSTVWXYZ";

    private SecureTokens() {
    }

    static String newCartToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String newOrderNumber() {
        StringBuilder number = new StringBuilder("ORD-");
        for (int i = 0; i < 16; i++) {
            number.append(READABLE.charAt(RANDOM.nextInt(READABLE.length())));
        }
        return number.toString();
    }

    static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
