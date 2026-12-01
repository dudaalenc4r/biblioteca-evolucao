# Biblioteca Web — evolução do sistema legado para Spring Boot MVC

Evolução do sistema **Library Management System using Java Swing**
(smaranng/Library-Management-System-using-Java-Swing, commit `1398317`) para uma aplicação web em
**Spring Boot 3 + Spring MVC + Thymeleaf**, com Spring Security, login social OAuth 2.0 (Google e GitHub),
controle de acesso por perfil (RBAC), DTOs com Bean Validation, MapStruct, JPA e migrações Flyway.

> **Status de verificação — leia antes de entregar.** O ambiente em que este código foi escrito não tinha
> acesso ao Maven Central, então **o projeto não foi compilado nem executado aqui**. O que foi realmente
> verificado está na seção [Verificação](#verificação). O primeiro passo da equipe deve ser rodar `mvn verify`.

## Sumário

1. [Stack](#stack)
2. [Como executar](#como-executar)
3. [Arquitetura](#arquitetura)
4. [Segurança](#segurança)
5. [Regras de negócio herdadas do legado](#regras-de-negócio-herdadas-do-legado)
6. [Migração dos dados do legado](#migração-dos-dados-do-legado)
7. [Testes](#testes)
8. [Verificação](#verificação)
9. [Limitações conhecidas](#limitações-conhecidas)

## Stack

| Camada | Tecnologia |
|---|---|
| Linguagem / build | Java 17, Maven |
| Framework | Spring Boot 3.3.5 (Web MVC, Validation, Data JPA, Security, OAuth2 Client) |
| Telas | Thymeleaf + thymeleaf-extras-springsecurity6, CSS próprio (sem JavaScript) |
| Mapeamento DTO ↔ entidade | MapStruct 1.6.2 |
| Banco | MySQL 8 / MariaDB 10.6+ em produção; H2 (modo MySQL) em desenvolvimento e testes |
| Esquema | Flyway (`src/main/resources/db/migration`) |
| Testes | JUnit 5, Mockito, AssertJ, Spring Security Test, MockMvc |

## Como executar

### 1. Desenvolvimento (sem instalar banco)

```bash
mvn spring-boot:run
```

Abra http://localhost:8080. O perfil `dev` (padrão) usa H2 em arquivo (`./data/`), carrega 11 livros do
legado e cria dois usuários de demonstração:

| Perfil | E-mail | Senha |
|---|---|---|
| Administrador | `admin@biblioteca.local` | `Admin@12345` |
| Leitor | `leitor@biblioteca.local` | `Leitor@12345` |

Essas senhas existem **só no perfil dev** e podem ser trocadas por variáveis de ambiente
(`APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD`). Para começar do zero, apague a pasta `data/`.

### 2. Com MySQL ou MariaDB

```sql
CREATE DATABASE biblioteca CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'biblioteca'@'%' IDENTIFIED BY 'troque-esta-senha';
GRANT ALL PRIVILEGES ON biblioteca.* TO 'biblioteca'@'%';
```

```bash
export DB_URL=jdbc:mysql://localhost:3306/biblioteca      # MariaDB: jdbc:mariadb://localhost:3306/biblioteca
export DB_USER=biblioteca
export DB_PASSWORD=troque-esta-senha
export APP_ADMIN_EMAIL=voce@exemplo.com
export APP_ADMIN_PASSWORD='uma-senha-forte-123'
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

O Flyway cria as tabelas na primeira execução. O administrador inicial só é criado se o e-mail ainda não
existir; depois disso as variáveis podem ser removidas.

### 3. Login social (Google e GitHub)

Ative o perfil `oauth` junto com `dev` ou `mysql`. Sem esse perfil a aplicação funciona normalmente,
só sem os botões de login social.

**Google** — Google Cloud Console → APIs e serviços → Credenciais → *ID do cliente OAuth* (aplicativo da Web):
- URI de redirecionamento autorizado: `http://localhost:8080/login/oauth2/code/google`

**GitHub** — Settings → Developer settings → OAuth Apps → *New OAuth App*:
- Authorization callback URL: `http://localhost:8080/login/oauth2/code/github`

```bash
export GOOGLE_CLIENT_ID=...    GOOGLE_CLIENT_SECRET=...
export GITHUB_CLIENT_ID=...    GITHUB_CLIENT_SECRET=...
mvn spring-boot:run -Dspring-boot.run.profiles=dev,oauth
```

Quem entra pelo Google ou GitHub vira **leitor** (MEMBER). Um administrador pode promovê-lo em
*Administração → Usuários*. O arquivo `.env.example` lista todas as variáveis; credenciais nunca vão para o Git.

## Arquitetura

```
br.ucsal.biblioteca
├── controller   Recebe a requisição, valida o DTO (@Valid), chama o serviço, escolhe a tela
├── service      Regras de negócio e transações (@Transactional); nunca devolve entidades
├── repository   Spring Data JPA
├── entity       Entidades JPA (User, Book, Loan, Feedback) e enums
├── dto          Entrada (…Request, com Bean Validation) e saída (…Response) separadas por assunto
├── mapper       Interfaces MapStruct; unmappedTargetPolicy = ERROR (campo esquecido quebra a compilação)
├── validation   @StrongPassword, @PasswordsMatch e seus validadores
├── security     SecurityConfig, principal único, login com senha, login OAuth2, usuários iniciais
├── config       Propriedades tipadas (app.loan, app.bootstrap) e Clock injetável
└── exception    Exceções de negócio e @ControllerAdvice que renderiza a página de erro
```

Fluxo de uma requisição: `Controller → (DTO validado) → Service → Repository → Entity`, e na volta
`Entity → Mapper → Response DTO → Thymeleaf`. As telas nunca recebem entidades JPA, e `open-in-view`
está desligado, então nenhuma consulta acontece durante a renderização.

Decisões principais:

- **DTOs como classes com getters/setters**, não `record`: o `th:field` do Thymeleaf precisa de propriedades JavaBean.
- **Cadastro, edição e resposta são DTOs diferentes.** `BookUpdateRequest` não tem `code` nem `status`,
  então não há como alterá-los pelo formulário, mesmo forjando a requisição.
- **`Clock` injetado** no serviço de empréstimos: os testes fixam a data e verificam prazo e multa sem depender do dia em que rodam.
- **`ddl-auto: none`**: o esquema é responsabilidade exclusiva do Flyway.

### Rotas e permissões

| Rota | Método | Quem acessa |
|---|---|---|
| `/login`, `/register` | GET/POST | público |
| `/books`, `/books/{id}` | GET | autenticado |
| `/books/{id}/borrow` | POST | autenticado |
| `/loans`, `/loans/{id}/return` | GET / POST | autenticado (só os próprios empréstimos; ADMIN pode todos) |
| `/feedback` | GET/POST | autenticado |
| `/books/new`, `/books/{id}/edit`, `/books`, `/books/{id}`, `/books/{id}/delete` | GET/POST | ADMIN |
| `/admin/loans`, `/admin/users/**`, `/admin/feedback` | GET/POST | ADMIN |

As regras de ADMIN estão em dois lugares de propósito: nas URLs (`SecurityConfig`) e nos métodos (`@PreAuthorize`).

## Segurança

- **Senhas** com BCrypt (fator 12). O hash nunca sai da camada de segurança: `UserResponse` não tem esse
  campo e o principal descarta o hash após o login (`eraseCredentials`).
- **Política de senha**: mínimo de 8 caracteres, com letras e números, e confirmação obrigatória.
- **Mensagens de login genéricas** ("E-mail ou senha inválidos"), sem revelar se o e-mail existe.
- **OAuth 2.0** via Spring Security OAuth2 Client: exige e-mail verificado (Google: `email_verified`;
  GitHub: e-mail primário verificado em `/user/emails`). Uma conta social **não é vinculada automaticamente**
  a uma conta com senha de mesmo e-mail, para evitar que alguém assuma a conta de outra pessoa.
- **Sessão**: cookie `HttpOnly` e `SameSite=Lax`, troca do id da sessão no login, expiração em 30 minutos,
  logout por POST que invalida a sessão e apaga o cookie.
- **Mudanças de perfil valem na hora**: `CurrentUserRefreshFilter` confere o usuário no banco a cada requisição.
  Conta desativada perde a sessão; perfil alterado é atualizado sem novo login.
- **CSRF** ativo em todos os formulários (o Thymeleaf insere o token automaticamente).
- **Cabeçalhos**: Content-Security-Policy restritiva (sem scripts nem estilos inline), `frame-ancestors 'none'`,
  `X-Content-Type-Options`, `Referrer-Policy`.
- **Erros** sem pilha nem mensagem interna (`server.error.include-*: never`); conflitos de banco viram mensagens amigáveis.
- **Paginação com ordenação fixa**: o usuário não escolhe o campo de ordenação, então não dá para ordenar por campos internos.
- **Segredos** só em variáveis de ambiente; nada de senha de banco no código (o legado tinha `root` sem senha fixo no código).

## Regras de negócio herdadas do legado

| Regra do legado | Como ficou |
|---|---|
| Prazo de 15 dias | `app.loan.days` (padrão 15) |
| Multa de 1,00 por dia de atraso | `app.loan.fine-per-day` (padrão 1.00), calculada em `LoanPolicy` |
| Um empréstimo ativo por leitor | Verificado no serviço **e** garantido no banco (índice único em coluna gerada) |
| Livro emprestado não pode ser emprestado de novo | Idem, mais bloqueio otimista (`@Version`) no livro |
| Uma avaliação por leitor, cinco opções | `feedback.user_id UNIQUE` + enum `FeedbackRating` |

Problemas do legado corrigidos nesta versão:

- **D-05 — livro "preso"**: no legado, a mudança de situação do livro e o registro do empréstimo eram
  comandos separados; uma falha no meio deixava o livro como emprestado sem empréstimo. Agora tudo ocorre
  na mesma transação, e o banco recusa estados inconsistentes.
- **D-20 — `Row_Number` como nome de coluna**: palavra reservada no MySQL 8 e no MariaDB 10.11. O novo esquema não a usa.
- **Senha em texto puro** na tabela `password_details` e **credenciais do banco fixas no código**: substituídas por BCrypt e variáveis de ambiente.
- **Histórico perdido**: o legado apagava o vínculo na devolução; agora cada empréstimo fica registrado com data de devolução e multa.

## Migração dos dados do legado

`scripts/migracao/migrar-dados-legado.sql` copia os dados do banco `lms` (legado) para o banco `biblioteca`
(já criado pelo Flyway). Rode a aplicação uma vez com o perfil `mysql` para criar as tabelas e depois:

```bash
mysql -u root -p < scripts/migracao/migrar-dados-legado.sql
```

O script migra livros (corrigindo livros presos), clientes como leitores, empréstimos ativos e avaliações.
**Senhas não são migradas** (o legado só tinha a do administrador, em texto puro): os leitores migrados
recebem e-mail provisório `<id>@legado.biblioteca.local` e o administrador deve atualizar os cadastros.
Resultado verificado com o `lms.sql` original no MariaDB 10.11: 11 livros, 4 leitores, 2 empréstimos ativos,
2 avaliações e 1 livro preso corrigido.

## Testes

```bash
mvn test
```

| Classe | Tipo | O que cobre |
|---|---|---|
| `LoanPolicyTest` | unidade | prazo, multa, início do atraso |
| `LoanServiceTest` | unidade (Mockito, relógio fixo) | empréstimo, recusas, conflito de banco, devolução com multa, dono × admin |
| `RegisterRequestValidationTest` | unidade | senha fraca, confirmação diferente, e-mail inválido |
| `UserMapperTest` | unidade | DTO de usuário sem campos sensíveis |
| `WebFlowIntegrationTest` | integração (Spring Boot + H2 + Flyway + MockMvc) | redirecionamento ao login, 403 para leitor em área admin, CSRF, cabeçalhos, cadastro com BCrypt e login, empréstimo e devolução de ponta a ponta, restrição do banco, conta desativada, validação de formulário, renderização de todas as telas |

## Verificação

O que foi **executado de fato** durante o desenvolvimento:

- `V1__esquema_inicial.sql` aplicado no **MariaDB 10.11** e no **H2 (modo MySQL)**: o banco recusou segundo
  empréstimo ativo do mesmo leitor, do mesmo livro e custo negativo, e aceitou novo empréstimo após a devolução.
- Script de migração executado no MariaDB com o `lms.sql` original (números na seção acima).
- Análise sintática de todos os 59 arquivos Java com o compilador `javac 21` (`--release 17`): zero erros.
- Verificação de balanceamento de tags dos 14 templates, das referências a fragmentos e dos nomes de telas devolvidos pelos controllers.

O que **não** foi executado, por falta de acesso ao Maven Central:

- Compilação completa (resolução de tipos do Spring e geração do código MapStruct).
- `mvn test` e a subida da aplicação.
- Login real com Google e GitHub (depende de credenciais da equipe).

## Limitações conhecidas

- Não há recuperação de senha por e-mail nem confirmação de e-mail no cadastro local.
- Não há limite de tentativas de login (proteção contra força bruta) — próximo passo recomendado.
- Sessões ficam na memória do servidor; para mais de uma instância seria preciso Spring Session.
- Optou-se por sessão com cookie, e não por token (JWT), porque a aplicação é MVC com telas no servidor.
  Uma API REST com tokens pode ser adicionada depois reaproveitando os serviços e DTOs.
- Excluir livro só é permitido se ele nunca foi emprestado, para preservar o histórico.
