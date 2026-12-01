package br.ucsal.biblioteca.service;

import br.ucsal.biblioteca.dto.book.BookCreateRequest;
import br.ucsal.biblioteca.dto.book.BookResponse;
import br.ucsal.biblioteca.dto.book.BookUpdateRequest;
import br.ucsal.biblioteca.entity.Book;
import br.ucsal.biblioteca.exception.BusinessException;
import br.ucsal.biblioteca.exception.ResourceNotFoundException;
import br.ucsal.biblioteca.mapper.BookMapper;
import br.ucsal.biblioteca.repository.BookRepository;
import br.ucsal.biblioteca.repository.LoanRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository bookRepository;
    private final LoanRepository loanRepository;
    private final BookMapper bookMapper;

    public BookService(BookRepository bookRepository, LoanRepository loanRepository, BookMapper bookMapper) {
        this.bookRepository = bookRepository;
        this.loanRepository = loanRepository;
        this.bookMapper = bookMapper;
    }

    /** Busca por parte do título (vazio = todos). */
    public Page<BookResponse> search(String title, Pageable pageable) {
        String term = title == null ? "" : title.trim();
        return bookRepository.findByTitleContainingIgnoreCase(term, pageable).map(bookMapper::toResponse);
    }

    public BookResponse findById(Long id) {
        return bookMapper.toResponse(getBook(id));
    }

    public BookUpdateRequest getForEdit(Long id) {
        return bookMapper.toUpdateRequest(getBook(id));
    }

    @Transactional
    public BookResponse create(BookCreateRequest request) {
        String code = request.getCode().trim().toUpperCase();
        if (bookRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException("Já existe um livro com o código " + code + ".");
        }
        Book book = bookMapper.toEntity(request);
        book.setCode(code);
        book.setSerialNumber(StringUtils.hasText(request.getSerialNumber()) ? request.getSerialNumber().trim() : null);
        return bookMapper.toResponse(bookRepository.saveAndFlush(book));
    }

    @Transactional
    public BookResponse update(Long id, BookUpdateRequest request) {
        Book book = getBook(id);
        bookMapper.updateEntity(request, book);
        book.setSerialNumber(StringUtils.hasText(request.getSerialNumber()) ? request.getSerialNumber().trim() : null);
        return bookMapper.toResponse(bookRepository.saveAndFlush(book));
    }

    /** Só exclui livros que nunca foram emprestados, para não apagar o histórico. */
    @Transactional
    public void delete(Long id) {
        Book book = getBook(id);
        if (loanRepository.existsByBookId(book.getId())) {
            throw new BusinessException("Este livro tem histórico de empréstimos e não pode ser excluído.");
        }
        bookRepository.delete(book);
    }

    private Book getBook(Long id) {
        return bookRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Livro", id));
    }
}
