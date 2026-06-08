package com.taller.charges.utils;

import org.apache.commons.lang3.StringUtils;

public class MaskingUtils {

    /**
     * Retains the first 3 characters and replaces the rest with *
     */
    public static String mask(String input) {
        if (StringUtils.isBlank(input)) {
            return "";
        }

        // If the string is too short, mask the whole thing to stay safe
        if (input.length() <= 3) {
            return StringUtils.repeat('*', input.length());
        }

        String prefix = StringUtils.left(input, 3);
        int remainingLength = input.length() - 3;

        return prefix + StringUtils.repeat('*', remainingLength);
    }

    /**
     * Optional: An even better way to mask emails specifically,
     * which preserves the domain structure (e.g., bru***@example.com)
     */
    public static String maskEmail(String email) {
        if (StringUtils.isBlank(email) || !email.contains("@")) {
            return mask(email);
        }

        String[] parts = email.split("@");
        String localPart = parts[0];
        String domain = parts[1];

        return mask(localPart) + "@" + domain;
    }
}