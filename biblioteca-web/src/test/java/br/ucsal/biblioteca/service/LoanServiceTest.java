package br.ucsal.biblioteca.service;

import br.ucsal.biblioteca.config.LoanProperties;
import br.ucsal.biblioteca.dto.loan.LoanResponse;
import br.ucsal.biblioteca.entity.Book;
import br.ucsal.biblioteca.entity.BookStatus;
import br.ucsal.biblioteca.entity.Loan;
import br.ucsal.biblioteca.entity.User;
import br.ucsal.biblioteca.exception.BusinessException;
import br.ucsal.biblioteca.exception.ResourceNotFoundException;
import br.ucsal.biblioteca.mapper.LoanMapper;
import br.ucsal.biblioteca.repository.BookRepository;
import br.ucsal.biblioteca.repository.LoanRepository;
import br.ucsal.biblioteca.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoanServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);

    private final LoanRepository loanRepository = mock(LoanRepository.class);
    private final BookRepository bookRepository = mock(BookRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private LoanService service;

    private User member;
    private Book book;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
        LoanPolicy policy = new LoanPolicy(new LoanProperties(15, new BigDecimal("1.00")));
        LoanMapper mapper = Mappers.getMapper(LoanMapper.class);
        service = new LoanService(loanRepository, bookRepository, userRepository, policy, mapper, clock);

        member = new User();
        member.setId(10L);
        member.setName("Ana");
        member.setEmail("ana@exemplo.com");

        book = new Book();
        book.setId(1L);
        book.setCode("LIV-001");
        book.setTitle("Dom Casmurro");

        when(userRepository.findById(10L)).thenReturn(Optional.of(member));
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(loanRepository.saveAndFlush(any(Loan.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void emprestaLivroDisponivelComPrazoDeQuinzeDias() {
        LoanResponse response = service.borrow(1L, 10L);

        assertThat(book.getStatus()).isEqualTo(BookStatus.BORROWED);
        assertThat(response.getBorrowedDate()).isEqualTo(TODAY);
        assertThat(response.getDueDate()).isEqualTo(TODAY.plusDays(15));
        assertThat(response.getBookCode()).isEqualTo("LIV-001");
        assertThat(response.isOverdue()).isFalse();
    }

    @Test
    void recusaSegundoEmprestimoAtivoDoMesmoLeitor() {
        when(loanRepository.existsByUserIdAndReturnedDateIsNull(10L)).thenReturn(true);

        assertThatThrownBy(() -> service.borrow(1L, 10L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("já tem um livro emprestado");
        assertThat(book.getStatus()).isEqualTo(BookStatus.AVAILABLE);
        verify(loanRepository, never()).saveAndFlush(any());
    }

    @Test
    void recusaLivroJaEmprestado() {
        book.setStatus(BookStatus.BORROWED);

        assertThatThrownBy(() -> service.borrow(1L, 10L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("já está emprestado");
    }

    @Test
    void conflitoNoBancoViraMensagemDeNegocio() {
        when(loanRepository.saveAndFlush(any(Loan.class)))
                .thenThrow(new DataIntegrityViolationException("uk_loans_active_book"));

        assertThatThrownBy(() -> service.borrow(1L, 10L)).isInstanceOf(BusinessException.class);
    }

    @Test
    void devolucaoComAtrasoCalculaMultaELiberaOLivro() {
        Loan loan = activeLoan(TODAY.minusDays(19), TODAY.minusDays(4));

        LoanResponse response = service.returnBook(99L, 10L, false);

        assertThat(response.getReturnedDate()).isEqualTo(TODAY);
        assertThat(response.getFine()).isEqualByComparingTo("4.00");
        assertThat(loan.getBook().getStatus()).isEqualTo(BookStatus.AVAILABLE);
    }

    @Test
    void leitorNaoDevolveEmprestimoDeOutraPessoa() {
        activeLoan(TODAY.minusDays(2), TODAY.plusDays(13));

        assertThatThrownBy(() -> service.returnBook(99L, 77L, false))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void administradorPodeRegistrarDevolucaoDeQualquerLeitor() {
        activeLoan(TODAY.minusDays(2), TODAY.plusDays(13));

        LoanResponse response = service.returnBook(99L, 1L, true);

        assertThat(response.getFine()).isEqualByComparingTo("0.00");
    }

    @Test
    void naoDevolveDuasVezes() {
        Loan loan = activeLoan(TODAY.minusDays(2), TODAY.plusDays(13));
        loan.setReturnedDate(TODAY.minusDays(1));

        assertThatThrownBy(() -> service.returnBook(99L, 10L, false))
                .isInstanceOf(BusinessException.class);
    }

    private Loan activeLoan(LocalDate borrowed, LocalDate due) {
        book.setStatus(BookStatus.BORROWED);
        Loan loan = new Loan();
        loan.setId(99L);
        loan.setBook(book);
        loan.setUser(member);
        loan.setBorrowedDate(borrowed);
        loan.setDueDate(due);
        when(loanRepository.findById(99L)).thenReturn(Optional.of(loan));
        return loan;
    }
}
