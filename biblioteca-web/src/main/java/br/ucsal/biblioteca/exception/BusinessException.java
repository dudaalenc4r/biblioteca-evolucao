package br.ucsal.biblioteca.exception;

/** Operação recusada por uma regra de negócio. A mensagem é exibida ao usuário. */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
