package br.ucsal.biblioteca.controller;

import br.ucsal.biblioteca.config.LoanProperties;
import br.ucsal.biblioteca.dto.book.BookCreateRequest;
import br.ucsal.biblioteca.dto.book.BookResponse;
import br.ucsal.biblioteca.dto.book.BookUpdateRequest;
import br.ucsal.biblioteca.exception.BusinessException;
import br.ucsal.biblioteca.security.AppUserPrincipal;
import br.ucsal.biblioteca.service.BookService;
import br.ucsal.biblioteca.service.LoanService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/books")
public class BookController {

    private static final int PAGE_SIZE = 10;

    private final BookService bookService;
    private final LoanService loanService;
    private final LoanProperties loanProperties;

    public BookController(BookService bookService, LoanService loanService, LoanProperties loanProperties) {
        this.bookService = bookService;
        this.loanService = loanService;
        this.loanProperties = loanProperties;
    }

    /** Ordenação fixa por título: o cliente não escolhe a propriedade (evita ordenar por campos internos). */
    @GetMapping
    public String list(@RequestParam(name = "q", required = false) String query,
                       @RequestParam(name = "page", defaultValue = "0") int page, Model model) {
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by("title").ascending());
        Page<BookResponse> books = bookService.search(query, pageRequest);
        model.addAttribute("books", books);
        model.addAttribute("q", query == null ? "" : query);
        return "books/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("book", bookService.findById(id));
        model.addAttribute("loanDays", loanProperties.days());
        return "books/detail";
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('ADMIN')")
    public String createForm(Model model) {
        model.addAttribute("form", new BookCreateRequest());
        return "books/form-create";
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public String create(@Valid @ModelAttribute("form") BookCreateRequest form, BindingResult result,
                         RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "books/form-create";
        }
        try {
            BookResponse created = bookService.create(form);
            redirect.addFlashAttribute("success", "Livro cadastrado.");
            return "redirect:/books/" + created.getId();
        } catch (BusinessException e) {
            result.rejectValue("code", "duplicate", e.getMessage());
            return "books/form-create";
        }
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasRole('ADMIN')")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("book", bookService.findById(id));
        model.addAttribute("form", bookService.getForEdit(id));
        return "books/form-edit";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") BookUpdateRequest form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("book", bookService.findById(id));
            return "books/form-edit";
        }
        bookService.update(id, form);
        redirect.addFlashAttribute("success", "Livro atualizado.");
        return "redirect:/books/" + id;
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            bookService.delete(id);
            redirect.addFlashAttribute("success", "Livro excluído.");
            return "redirect:/books";
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/books/" + id;
        }
    }

    @PostMapping("/{id}/borrow")
    public String borrow(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal principal,
                         RedirectAttributes redirect) {
        try {
            loanService.borrow(id, principal.getId());
            redirect.addFlashAttribute("success", "Empréstimo registrado. Confira a data de devolução abaixo.");
            return "redirect:/loans";
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/books/" + id;
        }
    }
}
