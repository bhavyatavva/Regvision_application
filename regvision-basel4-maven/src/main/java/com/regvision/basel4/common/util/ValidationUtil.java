package com.regvision.basel4.common.util;

import java.util.regex.Pattern;

public final class ValidationUtil {
    private static final Pattern EMP_ID = Pattern.compile("^[A-Za-z0-9]{4,12}$");
    private static final Pattern EMAIL = Pattern.compile("^[^\s@]+@[^\s@]+\.[^\s@]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^[+]?[\d\s()-]{7,20}$");
    private static final Pattern FULL_NAME = Pattern.compile("^[A-Za-z][A-Za-z .'-]{1,59}$");

    private ValidationUtil() {
    }

    public static String validateEmployeeId(String value) {
        String id = value == null ? "" : value.trim();
        if (id.isEmpty()) return "Enter your Employee ID.";
        if (!EMP_ID.matcher(id).matches()) {
            return "Employee ID should be 4-12 letters or digits (e.g. EMP1001).";
        }
        return null;
    }

    public static String validateFullName(String value) {
        String name = value == null ? "" : value.trim();
        if (name.length() < 2) return "Enter your full name.";
        if (name.length() > 60) return "Name is too long (max 60 characters).";
        if (!FULL_NAME.matcher(name).matches()) {
            return "Name can contain letters, spaces, . ' and - only.";
        }
        return null;
    }

    public static String validateEmail(String value) {
        String email = value == null ? "" : value.trim();
        if (email.isEmpty()) return "Email is required.";
        if (!EMAIL.matcher(email).matches()) return "Enter a valid email address.";
        return null;
    }

    public static String validatePhone(String value, boolean required) {
        String phone = value == null ? "" : value.trim();
        if (phone.isEmpty()) {
            return required ? "Mobile number is required." : null;
        }
        if (!PHONE.matcher(phone).matches()) return "Enter a valid phone number.";
        return null;
    }

    public static String validatePasswordComplexity(String pw, int minLen, int maxLen) {
        if (pw == null || pw.isEmpty()) return "Enter a new password.";
        if (pw.length() < minLen) return "Password must be at least " + minLen + " characters.";
        if (pw.length() > maxLen) return "Password must be at most " + maxLen + " characters.";
        if (!pw.chars().anyMatch(Character::isUpperCase)) return "Password must contain one uppercase letter.";
        if (!pw.chars().anyMatch(Character::isLowerCase)) return "Password must contain one lowercase letter.";
        if (!pw.chars().anyMatch(Character::isDigit)) return "Password must contain one number.";
        if (pw.chars().allMatch(Character::isLetterOrDigit)) return "Password must contain one special character.";
        return null;
    }

    public static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}
