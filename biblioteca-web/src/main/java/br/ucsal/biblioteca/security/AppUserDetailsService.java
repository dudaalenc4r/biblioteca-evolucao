package br.ucsal.biblioteca.security;

import br.ucsal.biblioteca.repository.UserRepository;
import br.ucsal.biblioteca.service.UserService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Login com e-mail e senha. Contas criadas por Google/GitHub não têm senha e por isso não entram por aqui. */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public AppUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        return userRepository.findByEmailIgnoreCase(UserService.normalizeEmail(email))
                .filter(user -> user.getPasswordHash() != null)
                .map(AppUserPrincipal::fromUser)
                // mensagem genérica: não revela se o e-mail existe
                .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas"));
    }
}
