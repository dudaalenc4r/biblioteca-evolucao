package br.ucsal.biblioteca.controller;

import br.ucsal.biblioteca.exception.BusinessException;
import br.ucsal.biblioteca.security.AppUserPrincipal;
import br.ucsal.biblioteca.service.LoanService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @GetMapping("/loans")
    public String myLoans(@AuthenticationPrincipal AppUserPrincipal principal, Model model) {
        model.addAttribute("loans", loanService.findByUser(principal.getId()));
        return "loans/my";
    }

    @PostMapping("/loans/{id}/return")
    public String returnBook(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal principal,
                             RedirectAttributes redirect) {
        String target = principal.isAdmin() ? "redirect:/admin/loans" : "redirect:/loans";
        try {
            var loan = loanService.returnBook(id, principal.getId(), principal.isAdmin());
            String message = loan.getFine() != null && loan.getFine().signum() > 0
                    ? "Livro devolvido com atraso. Multa: R$ " + loan.getFine() + "."
                    : "Livro devolvido no prazo. Obrigado!";
            redirect.addFlashAttribute("success", message);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return target;
    }

    @GetMapping("/admin/loans")
    @PreAuthorize("hasRole('ADMIN')")
    public String activeLoans(Model model) {
        model.addAttribute("loans", loanService.findActive());
        return "admin/loans";
    }
}
