package com.matheusorestes.dndCharacterSheet.domain.infra.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import static java.lang.annotation.ElementType.*;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/** Limits encoded byte length, including for multibyte passwords passed to BCrypt. */
@Target({FIELD, PARAMETER, RECORD_COMPONENT, TYPE_USE})
@Retention(RUNTIME)
@Constraint(validatedBy = Utf8SizeValidator.class)
public @interface Utf8Size {
    String message() default "must be at most {max} bytes in UTF-8";
    int max();
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
