package br.ucsal.biblioteca.controller;

import br.ucsal.biblioteca.dto.user.RegisterRequest;
import br.ucsal.biblioteca.exception.BusinessException;
import br.ucsal.biblioteca.service.UserService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.WebAttributes;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

@Controller
public class AuthController {

    private static final List<String> SUPPORTED_PROVIDERS = List.of("google", "github");

    private final UserService userService;
    private final ObjectProvider<ClientRegistrationRepository> clientRegistrations;

    public AuthController(UserService userService, ObjectProvider<ClientRegistrationRepository> clientRegistrations) {
        this.userService = userService;
        this.clientRegistrations = clientRegistrations;
    }

    @GetMapping("/login")
    public String login(Authentication authentication, HttpSession session, Model model) {
        if (isLoggedIn(authentication)) {
            return "redirect:/";
        }
        model.addAttribute("oauthProviders", configuredProviders());
        Object lastError = session.getAttribute(WebAttributes.AUTHENTICATION_EXCEPTION);
        if (lastError instanceof AuthenticationException exception) {
            model.addAttribute("loginError", messageFor(exception));
            session.removeAttribute(WebAttributes.AUTHENTICATION_EXCEPTION);
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Authentication authentication, Model model) {
        if (isLoggedIn(authentication)) {
            return "redirect:/";
        }
        model.addAttribute("form", new RegisterRequest());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterRequest form, BindingResult result,
                           RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "auth/register";
        }
        try {
            userService.register(form);
        } catch (BusinessException e) {
            result.rejectValue("email", "duplicate", e.getMessage());
            return "auth/register";
        }
        redirect.addFlashAttribute("success", "Conta criada. Entre com seu e-mail e senha.");
        return "redirect:/login";
    }

    private List<String> configuredProviders() {
        ClientRegistrationRepository repository = clientRegistrations.getIfAvailable();
        List<String> providers = new ArrayList<>();
        if (repository != null) {
            for (String id : SUPPORTED_PROVIDERS) {
                ClientRegistration registration = repository.findByRegistrationId(id);
                if (registration != null) {
                    providers.add(id);
                }
            }
        }
        return providers;
    }

    /** Mensagens genéricas para senha errada; mensagens específicas só para erros que não revelam contas. */
    private static String messageFor(AuthenticationException exception) {
        if (exception instanceof DisabledException) {
            return "Sua conta está desativada. Procure a biblioteca.";
        }
        if (exception instanceof OAuth2AuthenticationException oauth && oauth.getError().getDescription() != null) {
            return oauth.getError().getDescription();
        }
        return "E-mail ou senha inválidos.";
    }

    private static boolean isLoggedIn(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
