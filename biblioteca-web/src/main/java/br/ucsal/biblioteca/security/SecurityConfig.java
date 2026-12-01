package br.ucsal.biblioteca.security;

import br.ucsal.biblioteca.repository.UserRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

/**
 * Regras de acesso:
 * <ul>
 *   <li>públicas: login, cadastro, recursos estáticos e página de erro;</li>
 *   <li>/admin/** e alterações no acervo: somente ADMIN (também reforçado com @PreAuthorize nos controllers);</li>
 *   <li>todo o resto: usuário autenticado.</li>
 * </ul>
 * Sessão com cookie HttpOnly/SameSite=Lax (application.yml), troca de id de sessão no login, CSRF ativo em
 * todos os formulários e cabeçalhos de segurança (CSP, frame-ancestors, referrer-policy).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   AppOAuth2UserService oauth2UserService,
                                                   ObjectProvider<ClientRegistrationRepository> clientRegistrations,
                                                   UserRepository userRepository)
            throws Exception {
        http
                .addFilterBefore(new CurrentUserRefreshFilter(userRepository), AuthorizationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/register", "/error", "/css/**", "/images/**", "/favicon.ico").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/books/new", "/books/*/edit").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/books", "/books/*", "/books/*/delete").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/", false)
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID"))
                .sessionManagement(session -> session
                        .sessionFixation(fixation -> fixation.changeSessionId()))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'self'; img-src 'self' data:; style-src 'self'; script-src 'self'; "
                                        + "object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'"))
                        .referrerPolicy(referrer -> referrer
                                .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)));

        // O login social só é ligado quando há clientes configurados (perfil "oauth").
        // Sem isso a aplicação não subiria no perfil dev, que não tem credenciais do Google/GitHub.
        if (clientRegistrations.getIfAvailable() != null) {
            http.oauth2Login(oauth -> oauth
                    .loginPage("/login")
                    .defaultSuccessUrl("/", false)
                    .failureUrl("/login?error")
                    .userInfoEndpoint(userInfo -> userInfo.userService(oauth2UserService)));
        }
        return http.build();
    }
}
