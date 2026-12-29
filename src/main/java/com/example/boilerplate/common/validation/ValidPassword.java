package com.example.boilerplate.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Enforces the password policy. {@code null} is accepted; combine with {@code @NotNull} when required. */
@Documented
@Constraint(validatedBy = PasswordConstraintValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPassword {

    String message() default "must be at least 12 characters, at most 72 bytes, and contain uppercase, lowercase, digit and special characters";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
