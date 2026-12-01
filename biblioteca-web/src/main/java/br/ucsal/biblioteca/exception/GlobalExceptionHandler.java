package br.ucsal.biblioteca.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Tratamento centralizado de erros das telas. Nunca expõe pilha nem detalhes internos ao usuário.
 * AccessDeniedException não é tratada aqui: fica com o Spring Security (página 403 / redirecionamento ao login).
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(ResourceNotFoundException e, Model model) {
        return errorView(model, 404, e.getMessage());
    }

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    public String business(BusinessException e, Model model) {
        return errorView(model, 422, e.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String conflict(DataIntegrityViolationException e, HttpServletRequest request, Model model) {
        log.warn("Conflito de integridade em {}: {}", request.getRequestURI(), e.getMostSpecificCause().getMessage());
        return errorView(model, 409, "A operação conflita com dados já existentes. Atualize a página e tente novamente.");
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String concurrentUpdate(Model model) {
        return errorView(model, 409, "Outra pessoa alterou este registro ao mesmo tempo. Atualize a página e tente novamente.");
    }

    private static String errorView(Model model, int status, String message) {
        model.addAttribute("status", status);
        model.addAttribute("message", message);
        return "error";
    }
}
