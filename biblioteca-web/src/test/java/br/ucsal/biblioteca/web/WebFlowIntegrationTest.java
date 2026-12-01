package br.ucsal.biblioteca.web;

import br.ucsal.biblioteca.entity.Book;
import br.ucsal.biblioteca.entity.BookStatus;
import br.ucsal.biblioteca.entity.Role;
import br.ucsal.biblioteca.entity.User;
import br.ucsal.biblioteca.repository.BookRepository;
import br.ucsal.biblioteca.repository.LoanRepository;
import br.ucsal.biblioteca.repository.UserRepository;
import br.ucsal.biblioteca.security.AppUserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sobe a aplicação inteira (H2 em modo MySQL + migrações Flyway reais) e exercita segurança, RBAC,
 * telas Thymeleaf e as regras de empréstimo de ponta a ponta.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebFlowIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private LoanRepository loanRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private User admin;
    private User member;
    private Book book1;
    private Book book2;

    @BeforeEach
    void resetDatabase() {
        jdbc.update("DELETE FROM feedback");
        jdbc.update("DELETE FROM loans");
        jdbc.update("DELETE FROM books");
        jdbc.update("DELETE FROM users");
        admin = saveUser("Admin", "admin@teste.local", Role.ADMIN);
        member = saveUser("Leitora", "leitora@teste.local", Role.MEMBER);
        book1 = saveBook("T-001", "Dom Casmurro");
        book2 = saveBook("T-002", "Memórias Póstumas");
    }

    @Test
    void anonimoEhRedirecionadoParaOLogin() throws Exception {
        mvc.perform(get("/books"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void paginaDeLoginEhPublicaETemCabecalhosDeSeguranca() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Entrar na biblioteca")))
                .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void leitorNaoAcessaAreaAdministrativa() throws Exception {
        mvc.perform(get("/admin/users").with(user(principal(member)))).andExpect(status().isForbidden());
        mvc.perform(get("/books/new").with(user(principal(member)))).andExpect(status().isForbidden());
        mvc.perform(post("/books/" + book1.getId() + "/delete").with(csrf()).with(user(principal(member))))
                .andExpect(status().isForbidden());
    }

    @Test
    void administradorVeUsuariosSemHashDeSenha() throws Exception {
        mvc.perform(get("/admin/users").with(user(principal(admin))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("leitora@teste.local")))
                .andExpect(content().string(not(containsString("$2a$"))));
    }

    @Test
    void postSemTokenCsrfEhRecusado() throws Exception {
        mvc.perform(post("/books/" + book1.getId() + "/borrow").with(user(principal(member))))
                .andExpect(status().isForbidden());
        assertThat(loanRepository.count()).isZero();
    }

    @Test
    void leitorPegaUmLivroENaoConsegueSegundoAoMesmoTempo() throws Exception {
        mvc.perform(post("/books/" + book1.getId() + "/borrow").with(csrf()).with(user(principal(member))))
                .andExpect(redirectedUrl("/loans"));

        mvc.perform(post("/books/" + book2.getId() + "/borrow").with(csrf()).with(user(principal(member))))
                .andExpect(redirectedUrl("/books/" + book2.getId()))
                .andExpect(flash().attributeExists("error"));

        assertThat(loanRepository.count()).isEqualTo(1);
        assertThat(bookRepository.findById(book1.getId()).orElseThrow().getStatus()).isEqualTo(BookStatus.BORROWED);
        assertThat(bookRepository.findById(book2.getId()).orElseThrow().getStatus()).isEqualTo(BookStatus.AVAILABLE);

        mvc.perform(get("/loans").with(user(principal(member))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dom Casmurro")));
    }

    @Test
    void devolucaoLiberaOLivroParaOutroLeitor() throws Exception {
        mvc.perform(post("/books/" + book1.getId() + "/borrow").with(csrf()).with(user(principal(member))));
        Long loanId = loanRepository.findAll().get(0).getId();

        mvc.perform(post("/loans/" + loanId + "/return").with(csrf()).with(user(principal(member))))
                .andExpect(redirectedUrl("/loans"))
                .andExpect(flash().attributeExists("success"));

        assertThat(bookRepository.findById(book1.getId()).orElseThrow().getStatus()).isEqualTo(BookStatus.AVAILABLE);
        mvc.perform(post("/books/" + book1.getId() + "/borrow").with(csrf()).with(user(principal(admin))))
                .andExpect(redirectedUrl("/loans"));
    }

    @Test
    void bancoImpedeDoisEmprestimosAtivosDoMesmoLivro() {
        jdbc.update("INSERT INTO loans (book_id, user_id, borrowed_date, due_date) VALUES (?, ?, CURRENT_DATE, CURRENT_DATE)",
                book1.getId(), member.getId());
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO loans (book_id, user_id, borrowed_date, due_date) VALUES (?, ?, CURRENT_DATE, CURRENT_DATE)",
                book1.getId(), admin.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void cadastroCriaLeitorComSenhaEmBcryptEPermiteLogin() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("name", "Novo Leitor")
                        .param("email", "Novo@Teste.local")
                        .param("password", "Senha1234")
                        .param("confirmPassword", "Senha1234"))
                .andExpect(redirectedUrl("/login"));

        User created = userRepository.findByEmailIgnoreCase("novo@teste.local").orElseThrow();
        assertThat(created.getRole()).isEqualTo(Role.MEMBER);
        assertThat(created.getPasswordHash()).startsWith("$2a$12$").isNotEqualTo("Senha1234");

        mvc.perform(formLogin("/login").user("email", "novo@teste.local").password("Senha1234"))
                .andExpect(authenticated().withRoles("MEMBER"));
        mvc.perform(formLogin("/login").user("email", "novo@teste.local").password("errada123"))
                .andExpect(unauthenticated());
    }

    @Test
    void cadastroComEmailRepetidoMostraErroNoFormulario() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("name", "Outra")
                        .param("email", "leitora@teste.local")
                        .param("password", "Senha1234")
                        .param("confirmPassword", "Senha1234"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Já existe uma conta com este e-mail.")));
    }

    @Test
    void contaDesativadaPerdeASessaoNaProximaRequisicao() throws Exception {
        AppUserPrincipal session = principal(member);
        member.setEnabled(false);
        userRepository.save(member);

        mvc.perform(get("/books").with(user(session)))
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void administradorCadastraLivroComValidacao() throws Exception {
        mvc.perform(post("/books").with(csrf()).with(user(principal(admin)))
                        .param("code", "")
                        .param("title", "")
                        .param("author", "X")
                        .param("cost", "-1")
                        .param("section", "A")
                        .param("shelf", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Informe o código do livro.")))
                .andExpect(content().string(containsString("O custo não pode ser negativo.")));

        mvc.perform(post("/books").with(csrf()).with(user(principal(admin)))
                        .param("code", "t-003")
                        .param("title", "Iracema")
                        .param("author", "José de Alencar")
                        .param("cost", "39.90")
                        .param("section", "Literatura")
                        .param("shelf", "B2"))
                .andExpect(status().is3xxRedirection());
        assertThat(bookRepository.existsByCodeIgnoreCase("T-003")).isTrue();
    }

    @Test
    void telasPrincipaisRenderizam() throws Exception {
        mvc.perform(get("/books").with(user(principal(member)))).andExpect(status().isOk());
        mvc.perform(get("/books/" + book1.getId()).with(user(principal(member)))).andExpect(status().isOk());
        mvc.perform(get("/feedback").with(user(principal(member)))).andExpect(status().isOk());
        mvc.perform(get("/register")).andExpect(status().isOk());
        mvc.perform(get("/books/" + book1.getId() + "/edit").with(user(principal(admin)))).andExpect(status().isOk());
        mvc.perform(get("/admin/loans").with(user(principal(admin)))).andExpect(status().isOk());
        mvc.perform(get("/admin/feedback").with(user(principal(admin)))).andExpect(status().isOk());
        mvc.perform(get("/books/999999").with(user(principal(member)))).andExpect(status().isNotFound());
    }

    @Test
    void avaliacaoSoPodeSerEnviadaUmaVez() throws Exception {
        mvc.perform(post("/feedback").with(csrf()).with(user(principal(member))).param("rating", "GOOD"))
                .andExpect(flash().attributeExists("success"));
        mvc.perform(post("/feedback").with(csrf()).with(user(principal(member))).param("rating", "EXCELLENT"))
                .andExpect(flash().attributeExists("error"));
    }

    private AppUserPrincipal principal(User user) {
        return AppUserPrincipal.fromUser(user);
    }

    private User saveUser(String name, String email, Role role) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setRole(role);
        user.setPasswordHash(passwordEncoder.encode("Senha1234"));
        return userRepository.save(user);
    }

    private Book saveBook(String code, String title) {
        Book book = new Book();
        book.setCode(code);
        book.setTitle(title);
        book.setAuthor("Machado de Assis");
        book.setCost(new BigDecimal("30.00"));
        book.setSection("Literatura");
        book.setShelf("A1");
        return bookRepository.save(book);
    }
}
