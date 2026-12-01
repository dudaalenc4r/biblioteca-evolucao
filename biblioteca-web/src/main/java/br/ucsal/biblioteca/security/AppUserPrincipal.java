package br.ucsal.biblioteca.security;

import br.ucsal.biblioteca.entity.Role;
import br.ucsal.biblioteca.entity.User;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Usuário autenticado, o mesmo para login com senha e para Google/GitHub. Guarda só o necessário na sessão:
 * id, nome, e-mail e perfil. O hash da senha é descartado depois da autenticação ({@link #eraseCredentials()}).
 */
public class AppUserPrincipal implements UserDetails, OAuth2User, CredentialsContainer {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String displayName;
    private final String email;
    private final Role role;
    private final boolean enabled;
    private String passwordHash;
    private final Map<String, Object> attributes;

    private AppUserPrincipal(User user, Map<String, Object> attributes) {
        this.id = user.getId();
        this.displayName = user.getName();
        this.email = user.getEmail();
        this.role = user.getRole();
        this.enabled = user.isEnabled();
        this.passwordHash = user.getPasswordHash();
        this.attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }

    public static AppUserPrincipal fromUser(User user) {
        return new AppUserPrincipal(user, Map.of());
    }

    /** Para OAuth2 os atributos do provedor não são guardados: só os dados da nossa base interessam. */
    public static AppUserPrincipal fromOAuthUser(User user) {
        AppUserPrincipal principal = new AppUserPrincipal(user, Map.of("email", user.getEmail()));
        principal.passwordHash = null;
        return principal;
    }

    public Long getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.authority()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    /** Nome do principal para o Spring Security (sessão e clientes OAuth2 autorizados). */
    @Override
    public String getName() {
        return email;
    }

    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }
}
