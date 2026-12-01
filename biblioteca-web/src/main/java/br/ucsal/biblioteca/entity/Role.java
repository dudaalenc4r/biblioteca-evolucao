package br.ucsal.biblioteca.entity;

/** Papéis de acesso (RBAC). ADMIN = bibliotecário; MEMBER = leitor. */
public enum Role {
    ADMIN,
    MEMBER;

    /** Nome da autoridade no Spring Security (prefixo ROLE_). */
    public String authority() {
        return "ROLE_" + name();
    }
}
