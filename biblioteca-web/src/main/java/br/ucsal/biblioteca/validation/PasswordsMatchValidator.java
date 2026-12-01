package br.ucsal.biblioteca.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Objects;

public class PasswordsMatchValidator implements ConstraintValidator<PasswordsMatch, PasswordConfirmation> {

    @Override
    public boolean isValid(PasswordConfirmation value, ConstraintValidatorContext context) {
        if (value == null || value.getPassword() == null) {
            return true;   // a obrigatoriedade da senha é verificada por @NotBlank
        }
        boolean valid = Objects.equals(value.getPassword(), value.getConfirmPassword());
        if (!valid) {
            // associa o erro ao campo de confirmação, para aparecer ao lado dele no formulário
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("confirmPassword")
                    .addConstraintViolation();
        }
        return valid;
    }
}
