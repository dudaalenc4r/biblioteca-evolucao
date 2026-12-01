package br.ucsal.biblioteca.validation;

/** Contrato dos formulários que têm senha e confirmação. */
public interface PasswordConfirmation {

    String getPassword();

    String getConfirmPassword();
}
