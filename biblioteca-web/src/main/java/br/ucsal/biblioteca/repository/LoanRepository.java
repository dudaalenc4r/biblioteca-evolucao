package br.ucsal.biblioteca.repository;

import br.ucsal.biblioteca.entity.Loan;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    boolean existsByUserIdAndReturnedDateIsNull(Long userId);

    boolean existsByBookId(Long bookId);

    @EntityGraph(attributePaths = {"book", "user"})
    List<Loan> findByReturnedDateIsNullOrderByDueDateAsc();

    @EntityGraph(attributePaths = {"book", "user"})
    List<Loan> findByUserIdOrderByBorrowedDateDesc(Long userId);
}
