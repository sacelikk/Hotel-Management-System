package org.apache.maven.archetypes.hotelflow.Util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * NFR-01: Security - Secure Password Hashing Utility
 * Uses SHA-256 with cryptographic salt, supporting both hashed credentials
 * and fallback verification.
 */
public class PasswordUtil {

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Generates a salted SHA-256 hash in format "salt:hexHash".
     */
    public static String hashPassword(String password) {
        if (password == null || password.isEmpty()) {
            return "";
        }
        try {
            byte[] salt = new byte[16];
            RANDOM.nextBytes(salt);
            String saltBase64 = Base64.getEncoder().encodeToString(salt);

            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            byte[] hashed = md.digest(password.getBytes(StandardCharsets.UTF_8));

            StringBuilder sb = new StringBuilder();
            for (byte b : hashed) {
                sb.append(String.format("%02x", b));
            }
            return saltBase64 + ":" + sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Verifies plain text password against stored hash (salted or legacy plain text).
     */
    public static boolean verifyPassword(String password, String storedHash) {
        if (password == null || storedHash == null) {
            return false;
        }

        // Salted hash format: "salt:hash"
        if (storedHash.contains(":")) {
            String[] parts = storedHash.split(":", 2);
            if (parts.length == 2) {
                try {
                    byte[] salt = Base64.getDecoder().decode(parts[0]);
                    String expectedHex = parts[1];

                    MessageDigest md = MessageDigest.getInstance("SHA-256");
                    md.update(salt);
                    byte[] hashed = md.digest(password.getBytes(StandardCharsets.UTF_8));

                    StringBuilder sb = new StringBuilder();
                    for (byte b : hashed) {
                        sb.append(String.format("%02x", b));
                    }
                    return expectedHex.equalsIgnoreCase(sb.toString());
                } catch (Exception e) {
                    return false;
                }
            }
        }

        // Fallback for demo plain-text passwords (e.g. "123")
        return storedHash.equals(password);
    }
}
