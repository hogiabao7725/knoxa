package com.knoxa.backend.features.auth.service;

import java.security.SecureRandom;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class UsernameGenerator {

    private static final String DEFAULT_PREFIX = "user";
    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final Pattern INVALID_CHARS = Pattern.compile("[^a-z0-9._-]");
    private static final int PREFIX_MIN_LENGTH = 3;
    private static final int PREFIX_MAX_LENGTH = 42;
    private static final int SUFFIX_LENGTH = 6;

    private static final SecureRandom RANDOM = new SecureRandom();

    private UsernameGenerator() {
    }

    static String generate(String normalizedEmail) {
        return prefixOf(normalizedEmail) + "_" + randomSuffix();
    }

    private static String prefixOf(String email) {
        int atIndex = email.indexOf('@');
        String localPart = atIndex > 0 ? email.substring(0, atIndex) : "";
        String sanitized = INVALID_CHARS.matcher(localPart).replaceAll("");
        if (sanitized.length() < PREFIX_MIN_LENGTH) {
            return DEFAULT_PREFIX;
        }
        return sanitized.substring(0, Math.min(sanitized.length(), PREFIX_MAX_LENGTH));
    }

    private static String randomSuffix() {
        return RANDOM
                .ints(SUFFIX_LENGTH, 0, ALPHABET.length())
                .mapToObj(i -> String.valueOf(ALPHABET.charAt(i)))
                .collect(Collectors.joining());
    }
}
