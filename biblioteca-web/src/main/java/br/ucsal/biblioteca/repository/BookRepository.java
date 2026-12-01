package br.ucsal.biblioteca.repository;

import br.ucsal.biblioteca.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRepository extends JpaRepository<Book, Long> {

    /** Busca parcial e sem diferenciar maiúsculas (no legado: só título exato e só o primeiro resultado). */
    Page<Book> findByTitleContainingIgnoreCase(String title, Pageable pageable);

    boolean existsByCodeIgnoreCase(String code);
}
