package br.ucsal.biblioteca.validation;

import br.ucsal.biblioteca.dto.user.RegisterRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RegisterRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void cadastroValidoNaoTemErros() {
        assertThat(validator.validate(request("Senha1234", "Senha1234"))).isEmpty();
    }

    @Test
    void senhaSemNumeroEhRecusada() {
        assertThat(fields(validator.validate(request("somenteletras", "somenteletras")))).contains("password");
    }

    @Test
    void senhaCurtaEhRecusada() {
        assertThat(fields(validator.validate(request("abc123", "abc123")))).contains("password");
    }

    @Test
    void confirmacaoDiferenteApareceNoCampoDeConfirmacao() {
        assertThat(fields(validator.validate(request("Senha1234", "Senha9999")))).contains("confirmPassword");
    }

    @Test
    void emailInvalidoEhRecusado() {
        RegisterRequest request = request("Senha1234", "Senha1234");
        request.setEmail("nao-e-email");
        assertThat(fields(validator.validate(request))).contains("email");
    }

    private static RegisterRequest request(String password, String confirm) {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ana Souza");
        request.setEmail("ana@exemplo.com");
        request.setPassword(password);
        request.setConfirmPassword(confirm);
        return request;
    }

    private static Set<String> fields(Set<ConstraintViolation<RegisterRequest>> violations) {
        return violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(java.util.stream.Collectors.toSet());
    }
}
