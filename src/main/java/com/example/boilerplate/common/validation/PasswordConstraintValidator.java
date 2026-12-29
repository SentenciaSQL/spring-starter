package com.example.boilerplate.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;

public class PasswordConstraintValidator implements ConstraintValidator<ValidPassword, String> {

    public static final int MIN_LENGTH = 12;
    /** BCrypt only considers the first 72 bytes. */
    public static final int MAX_BYTES = 72;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || isCompliant(value);
    }

    public static boolean exceedsMaxBytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES;
    }

    public static boolean isCompliant(String value) {
        if (value == null || value.length() < MIN_LENGTH || exceedsMaxBytes(value)) {
            return false;
        }
        boolean upper = false;
        boolean lower = false;
        boolean digit = false;
        boolean special = false;
        for (char c : value.toCharArray()) {
            if (Character.isUpperCase(c)) {
                upper = true;
            } else if (Character.isLowerCase(c)) {
                lower = true;
            } else if (Character.isDigit(c)) {
                digit = true;
            } else {
                special = true;
            }
        }
        return upper && lower && digit && special;
    }
}
