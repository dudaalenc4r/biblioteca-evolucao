package br.ucsal.biblioteca.security;

import br.ucsal.biblioteca.entity.User;
import br.ucsal.biblioteca.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.WebAttributes;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Mantém a sessão coerente com o banco: se o administrador desativar a conta ou mudar o perfil de alguém,
 * isso vale já na próxima requisição, sem esperar o usuário sair e entrar de novo.
 * Não é um @Component de propósito: só deve rodar dentro da cadeia do Spring Security.
 */
public class CurrentUserRefreshFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;
    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    public CurrentUserRefreshFilter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/css/") || path.startsWith("/images/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AppUserPrincipal current) {
            Optional<User> user = userRepository.findById(current.getId());
            if (user.isEmpty() || !user.get().isEnabled()) {
                endSession(request, response);
                return;
            }
            if (user.get().getRole() != current.getRole()) {
                refreshAuthentication(user.get(), request, response);
            }
        }
        chain.doFilter(request, response);
    }

    private void endSession(HttpServletRequest request, HttpServletResponse response) throws IOException {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        request.getSession(true).setAttribute(WebAttributes.AUTHENTICATION_EXCEPTION,
                new DisabledException("Conta desativada"));
        response.sendRedirect(request.getContextPath() + "/login?error");
    }

    private void refreshAuthentication(User user, HttpServletRequest request, HttpServletResponse response) {
        AppUserPrincipal refreshed = AppUserPrincipal.fromOAuthUser(user);   // sem hash de senha
        Authentication updated = UsernamePasswordAuthenticationToken.authenticated(
                refreshed, null, refreshed.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(updated);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
    }
}
