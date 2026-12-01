package br.ucsal.biblioteca.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Validação de classe: a senha e a confirmação devem ser iguais. A classe anotada implementa {@link PasswordConfirmation}. */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PasswordsMatchValidator.class)
public @interface PasswordsMatch {

    String message() default "A confirmação não confere com a senha.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
