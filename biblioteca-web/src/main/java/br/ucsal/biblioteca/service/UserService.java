package br.ucsal.biblioteca.service;

import br.ucsal.biblioteca.dto.user.RegisterRequest;
import br.ucsal.biblioteca.dto.user.UserResponse;
import br.ucsal.biblioteca.entity.AuthProvider;
import br.ucsal.biblioteca.entity.Role;
import br.ucsal.biblioteca.entity.User;
import br.ucsal.biblioteca.exception.BusinessException;
import br.ucsal.biblioteca.exception.ResourceNotFoundException;
import br.ucsal.biblioteca.mapper.UserMapper;
import br.ucsal.biblioteca.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    /** Cadastro público: sempre cria um leitor (MEMBER) com senha em BCrypt. */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("Já existe uma conta com este e-mail.");
        }
        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setMobile(StringUtils.hasText(request.getMobile()) ? request.getMobile().trim() : null);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.MEMBER);
        user.setProvider(AuthProvider.LOCAL);
        return userMapper.toResponse(userRepository.saveAndFlush(user));
    }

    /**
     * Cria ou atualiza o usuário que entrou pelo Google/GitHub.
     * Não vincula automaticamente a uma conta local com o mesmo e-mail: isso permitiria assumir a conta
     * de outra pessoa caso o provedor devolvesse um e-mail não verificado.
     */
    @Transactional
    public User upsertOAuthUser(AuthProvider provider, String providerId, String email, String name) {
        Optional<User> existing = userRepository.findByProviderAndProviderId(provider, providerId);
        if (existing.isPresent()) {
            User user = existing.get();
            if (StringUtils.hasText(name)) {
                user.setName(name.trim());
            }
            return user;
        }
        String normalized = normalizeEmail(email);
        if (!StringUtils.hasText(normalized)) {
            throw new BusinessException("O provedor não informou um e-mail verificado.");
        }
        if (userRepository.existsByEmailIgnoreCase(normalized)) {
            throw new BusinessException("Este e-mail já está cadastrado. Entre com o método usado no cadastro.");
        }
        User user = new User();
        user.setName(StringUtils.hasText(name) ? name.trim() : normalized);
        user.setEmail(normalized);
        user.setRole(Role.MEMBER);
        user.setProvider(provider);
        user.setProviderId(providerId);
        return userRepository.saveAndFlush(user);
    }

    public List<UserResponse> listAll() {
        return userRepository.findAllByOrderByNameAsc().stream().map(userMapper::toResponse).toList();
    }

    @Transactional
    public void changeRole(Long userId, Role role, Long currentUserId) {
        User user = getUser(userId);
        if (user.getId().equals(currentUserId) && role != Role.ADMIN) {
            throw new BusinessException("Você não pode remover o seu próprio perfil de administrador.");
        }
        if (user.getRole() == Role.ADMIN && role != Role.ADMIN && userRepository.countByRole(Role.ADMIN) <= 1) {
            throw new BusinessException("O sistema precisa de pelo menos um administrador.");
        }
        user.setRole(role);
    }

    @Transactional
    public void setEnabled(Long userId, boolean enabled, Long currentUserId) {
        User user = getUser(userId);
        if (user.getId().equals(currentUserId) && !enabled) {
            throw new BusinessException("Você não pode desativar a sua própria conta.");
        }
        user.setEnabled(enabled);
    }

    private User getUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Usuário", id));
    }
}
