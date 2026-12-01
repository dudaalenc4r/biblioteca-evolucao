package br.ucsal.biblioteca.security;

import br.ucsal.biblioteca.config.BootstrapProperties;
import br.ucsal.biblioteca.entity.AuthProvider;
import br.ucsal.biblioteca.entity.Role;
import br.ucsal.biblioteca.entity.User;
import br.ucsal.biblioteca.repository.UserRepository;
import br.ucsal.biblioteca.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Cria o primeiro administrador (e, no perfil dev, um leitor de demonstração) a partir de variáveis de
 * ambiente. Nenhuma senha fica no código: em produção use APP_ADMIN_EMAIL e APP_ADMIN_PASSWORD.
 * Se o e-mail já existir, nada é alterado.
 */
@Component
public class BootstrapUsersRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapUsersRunner.class);

    private final BootstrapProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public BootstrapUsersRunner(BootstrapProperties properties, UserRepository userRepository,
                                PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        createIfMissing(properties.adminName(), properties.adminEmail(), properties.adminPassword(), Role.ADMIN);
        createIfMissing("Leitor de Demonstração", properties.demoMemberEmail(), properties.demoMemberPassword(), Role.MEMBER);
        if (userRepository.countByRole(Role.ADMIN) == 0) {
            log.warn("Nenhum administrador cadastrado. Defina APP_ADMIN_EMAIL e APP_ADMIN_PASSWORD e reinicie.");
        }
    }

    private void createIfMissing(String name, String email, String password, Role role) {
        if (!StringUtils.hasText(email)) {
            return;
        }
        String normalized = UserService.normalizeEmail(email);
        if (userRepository.existsByEmailIgnoreCase(normalized)) {
            return;
        }
        if (!StringUtils.hasText(password) || password.length() < 8) {
            log.warn("Usuário inicial {} não criado: senha ausente ou com menos de 8 caracteres.", normalized);
            return;
        }
        User user = new User();
        user.setName(StringUtils.hasText(name) ? name : normalized);
        user.setEmail(normalized);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        user.setProvider(AuthProvider.LOCAL);
        userRepository.save(user);
        log.info("Usuário inicial criado: {} ({})", normalized, role);
    }
}
