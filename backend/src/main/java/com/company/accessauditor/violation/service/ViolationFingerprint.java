package com.company.accessauditor.violation.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Computes the identity of an underlying issue: the same rule, employee and subject (for example,
 * the offending permission and policy) always give the same fingerprint.
 */
public final class ViolationFingerprint {

    private static final String ALGORITHM = "SHA-256";
    private static final char SEPARATOR = '|';

    private ViolationFingerprint() {
    }

    /**
     * @param subject what the rule found, built from stable ids; empty when the rule finds at most
     *                one issue per employee
     * @return 64 lowercase hexadecimal characters
     */
    public static String of(String ruleId, UUID employeeId, String subject) {
        String source = ruleId + SEPARATOR + employeeId + SEPARATOR + subject;
        try {
            byte[] digest = MessageDigest.getInstance(ALGORITHM).digest(source.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(ALGORITHM + " is not available", exception);
        }
    }
}
