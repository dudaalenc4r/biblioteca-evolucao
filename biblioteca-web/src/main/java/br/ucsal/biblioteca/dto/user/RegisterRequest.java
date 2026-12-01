package br.ucsal.biblioteca.dto.user;

import br.ucsal.biblioteca.validation.PasswordConfirmation;
import br.ucsal.biblioteca.validation.PasswordsMatch;
import br.ucsal.biblioteca.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Cadastro de leitor com e-mail e senha. */
@PasswordsMatch
public class RegisterRequest implements PasswordConfirmation {

    @NotBlank(message = "Informe seu nome.")
    @Size(max = 100, message = "O nome pode ter no máximo 100 caracteres.")
    private String name;

    @NotBlank(message = "Informe seu e-mail.")
    @Email(message = "E-mail inválido.")
    @Size(max = 150, message = "O e-mail pode ter no máximo 150 caracteres.")
    private String email;

    @Pattern(regexp = "^$|^[0-9()+\\- ]{8,20}$", message = "Celular inválido.")
    private String mobile;

    @NotBlank(message = "Informe uma senha.")
    @Size(max = 72, message = "A senha pode ter no máximo 72 caracteres.")
    @StrongPassword
    private String password;

    @NotBlank(message = "Confirme a senha.")
    private String confirmPassword;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    @Override
    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    @Override
    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
