package br.ucsal.biblioteca.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Usuários criados na inicialização quando ainda não existem (ver BootstrapUsersRunner). */
@ConfigurationProperties(prefix = "app.bootstrap")
public record BootstrapProperties(String adminName, String adminEmail, String adminPassword,
                                  String demoMemberEmail, String demoMemberPassword) {
}
