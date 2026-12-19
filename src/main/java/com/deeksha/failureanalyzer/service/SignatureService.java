package com.deeksha.failureanalyzer.service;

import com.deeksha.failureanalyzer.domain.FailedTransaction;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Step 1 of grouping: a cheap, deterministic signature. Failures with the same gateway, error code, payment method
 * and message "shape" land in the same group, so the LLM is called once per group instead of once per failure.
 */
@Service
public class SignatureService {

    /** Any token that contains a digit (ids, amounts, durations, order numbers) is replaced by a placeholder. */
    private static final Pattern TOKEN_WITH_DIGIT = Pattern.compile("\\b\\w*\\d\\w*\\b");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    public String compute(FailedTransaction t) {
        String canonical = String.join("|",
                normalize(t.getGateway()),
                normalize(t.getErrorCode()),
                normalize(t.getPaymentMethod()),
                normalizeMessage(t.getErrorMessage()));
        return sha256Hex(canonical);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizeMessage(String message) {
        if (message == null) {
            return "";
        }
        String out = TOKEN_WITH_DIGIT.matcher(message.toLowerCase(Locale.ROOT)).replaceAll("#");
        return WHITESPACE.matcher(out).replaceAll(" ").trim();
    }

    private static String sha256Hex(String input) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
