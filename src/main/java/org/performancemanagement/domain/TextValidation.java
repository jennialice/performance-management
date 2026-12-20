package org.performancemanagement.domain;

public final class TextValidation {
    private TextValidation() {}

    public static String text(String value, int limit) {
        String clean = value == null ? "" : value.strip();
        if (clean.length() > limit || clean.contains("\u0000")) {
            throw new IllegalArgumentException("Invalid text. Maximum length is " + limit + ".");
        }
        return clean;
    }

    public static String required(String value, int limit) {
        String clean = text(value, limit);
        if (clean.isBlank()) {
            throw new IllegalArgumentException("Please complete all required fields.");
        }
        return clean;
    }
}
