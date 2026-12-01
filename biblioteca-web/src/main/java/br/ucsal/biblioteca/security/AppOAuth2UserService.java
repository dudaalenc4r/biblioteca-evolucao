package br.ucsal.biblioteca.security;

import br.ucsal.biblioteca.entity.AuthProvider;
import br.ucsal.biblioteca.entity.User;
import br.ucsal.biblioteca.exception.BusinessException;
import br.ucsal.biblioteca.service.UserService;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * Login social (Google e GitHub). Lê os dados do provedor, exige e-mail verificado, cria ou atualiza o
 * usuário local como leitor (MEMBER) e devolve o mesmo {@link AppUserPrincipal} do login com senha.
 */
@Service
public class AppOAuth2UserService extends DefaultOAuth2UserService {

    private static final String GITHUB_EMAILS_URI = "https://api.github.com/user/emails";

    private final UserService userService;
    private final RestClient restClient;

    public AppOAuth2UserService(UserService userService, RestClient.Builder restClientBuilder) {
        this.userService = userService;
        this.restClient = restClientBuilder.build();
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) {
        OAuth2User oauthUser = super.loadUser(userRequest);
        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        ProviderUser providerUser = switch (registrationId) {
            case "google" -> fromGoogle(oauthUser);
            case "github" -> fromGithub(oauthUser, userRequest.getAccessToken().getTokenValue());
            default -> throw failure("unsupported_provider", "Provedor de login não suportado.");
        };
        try {
            User user = userService.upsertOAuthUser(providerUser.provider(), providerUser.id(),
                    providerUser.email(), providerUser.name());
            if (!user.isEnabled()) {
                throw failure("account_disabled", "Sua conta está desativada. Procure a biblioteca.");
            }
            return AppUserPrincipal.fromOAuthUser(user);
        } catch (BusinessException e) {
            throw failure("account_conflict", e.getMessage());
        }
    }

    private ProviderUser fromGoogle(OAuth2User user) {
        Map<String, Object> attrs = user.getAttributes();
        if (!Boolean.TRUE.equals(attrs.get("email_verified"))) {
            throw failure("email_not_verified", "Seu e-mail do Google não está verificado.");
        }
        return new ProviderUser(AuthProvider.GOOGLE, String.valueOf(attrs.get("sub")),
                (String) attrs.get("email"), (String) attrs.get("name"));
    }

    private ProviderUser fromGithub(OAuth2User user, String accessToken) {
        Map<String, Object> attrs = user.getAttributes();
        String name = attrs.get("name") != null ? (String) attrs.get("name") : (String) attrs.get("login");
        String email = primaryVerifiedGithubEmail(accessToken);
        if (email == null) {
            throw failure("email_not_verified", "Sua conta do GitHub não tem um e-mail principal verificado.");
        }
        return new ProviderUser(AuthProvider.GITHUB, String.valueOf(attrs.get("id")), email, name);
    }

    /** O e-mail do perfil público do GitHub pode vir vazio; o endpoint /user/emails informa o principal verificado. */
    private String primaryVerifiedGithubEmail(String accessToken) {
        try {
            List<Map<String, Object>> emails = restClient.get()
                    .uri(GITHUB_EMAILS_URI)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .accept(MediaType.parseMediaType("application/vnd.github+json"))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            if (emails == null) {
                return null;
            }
            return emails.stream()
                    .filter(e -> Boolean.TRUE.equals(e.get("primary")) && Boolean.TRUE.equals(e.get("verified")))
                    .map(e -> (String) e.get("email"))
                    .findFirst()
                    .orElse(null);
        } catch (RestClientException e) {
            throw failure("provider_error", "Não foi possível consultar o e-mail no GitHub.");
        }
    }

    private static OAuth2AuthenticationException failure(String code, String message) {
        return new OAuth2AuthenticationException(new OAuth2Error(code, message, null), message);
    }

    private record ProviderUser(AuthProvider provider, String id, String email, String name) {
    }
}
