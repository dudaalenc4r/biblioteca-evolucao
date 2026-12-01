package br.ucsal.biblioteca.service;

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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Empréstimo e devolução. Corrige o defeito D-05 do legado: a mudança de situação do livro e o registro
 * do empréstimo acontecem na mesma transação, e o banco garante (índices únicos) um empréstimo ativo por
 * leitor e por livro mesmo com requisições simultâneas.
 */
@Service
@Transactional(readOnly = true)
public class LoanService {

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final LoanPolicy loanPolicy;
    private final LoanMapper loanMapper;
    private final Clock clock;

    public LoanService(LoanRepository loanRepository, BookRepository bookRepository, UserRepository userRepository,
                       LoanPolicy loanPolicy, LoanMapper loanMapper, Clock clock) {
        this.loanRepository = loanRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.loanPolicy = loanPolicy;
        this.loanMapper = loanMapper;
        this.clock = clock;
    }

    @Transactional
    public LoanResponse borrow(Long bookId, Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Usuário", userId));
        if (loanRepository.existsByUserIdAndReturnedDateIsNull(userId)) {
            throw new BusinessException("Você já tem um livro emprestado. Devolva-o antes de pegar outro.");
        }
        Book book = bookRepository.findById(bookId).orElseThrow(() -> new ResourceNotFoundException("Livro", bookId));
        if (!book.isAvailable()) {
            throw new BusinessException("Este livro já está emprestado.");
        }
        LocalDate today = LocalDate.now(clock);
        book.setStatus(BookStatus.BORROWED);
        Loan loan = new Loan();
        loan.setBook(book);
        loan.setUser(user);
        loan.setBorrowedDate(today);
        loan.setDueDate(loanPolicy.dueDateFor(today));
        try {
            // flush imediato: conflitos de concorrência aparecem aqui, não no commit
            return toResponse(loanRepository.saveAndFlush(loan), today);
        } catch (DataIntegrityViolationException | ObjectOptimisticLockingFailureException e) {
            throw new BusinessException("Não foi possível concluir o empréstimo: o livro ou o leitor já tem um empréstimo ativo.");
        }
    }

    /** Devolve o livro. Só o próprio leitor ou um administrador podem devolver. */
    @Transactional
    public LoanResponse returnBook(Long loanId, Long currentUserId, boolean admin) {
        Loan loan = loanRepository.findById(loanId).orElseThrow(() -> new ResourceNotFoundException("Empréstimo", loanId));
        if (!admin && !loan.getUser().getId().equals(currentUserId)) {
            // mesma resposta de "não existe", para não revelar empréstimos de outras pessoas
            throw new ResourceNotFoundException("Empréstimo", loanId);
        }
        if (!loan.isActive()) {
            throw new BusinessException("Este empréstimo já foi encerrado.");
        }
        LocalDate today = LocalDate.now(clock);
        loan.setReturnedDate(today);
        loan.setFine(loanPolicy.fineFor(loan.getDueDate(), today));
        loan.getBook().setStatus(BookStatus.AVAILABLE);
        try {
            return toResponse(loanRepository.saveAndFlush(loan), today);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new BusinessException("O livro foi alterado por outra pessoa. Tente novamente.");
        }
    }

    public List<LoanResponse> findByUser(Long userId) {
        LocalDate today = LocalDate.now(clock);
        return loanRepository.findByUserIdOrderByBorrowedDateDesc(userId).stream()
                .map(loan -> toResponse(loan, today))
                .toList();
    }

    public List<LoanResponse> findActive() {
        LocalDate today = LocalDate.now(clock);
        return loanRepository.findByReturnedDateIsNullOrderByDueDateAsc().stream()
                .map(loan -> toResponse(loan, today))
                .toList();
    }

    private LoanResponse toResponse(Loan loan, LocalDate today) {
        LoanResponse response = loanMapper.toResponse(loan);
        if (loan.isActive()) {
            response.setOverdue(loanPolicy.isOverdue(loan.getDueDate(), today));
            response.setCurrentFine(loanPolicy.fineFor(loan.getDueDate(), today));
        } else {
            response.setOverdue(false);
            response.setCurrentFine(loan.getFine());
        }
        return response;
    }
}
