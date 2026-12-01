package br.ucsal.biblioteca.controller;

import br.ucsal.biblioteca.entity.Role;
import br.ucsal.biblioteca.exception.BusinessException;
import br.ucsal.biblioteca.security.AppUserPrincipal;
import br.ucsal.biblioteca.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userService.listAll());
        model.addAttribute("roles", Role.values());
        return "admin/users";
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable Long id, @RequestParam Role role,
                             @AuthenticationPrincipal AppUserPrincipal principal, RedirectAttributes redirect) {
        try {
            userService.changeRole(id, role, principal.getId());
            redirect.addFlashAttribute("success", "Perfil atualizado.");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/enabled")
    public String setEnabled(@PathVariable Long id, @RequestParam boolean enabled,
                             @AuthenticationPrincipal AppUserPrincipal principal, RedirectAttributes redirect) {
        try {
            userService.setEnabled(id, enabled, principal.getId());
            redirect.addFlashAttribute("success", enabled ? "Conta reativada." : "Conta desativada.");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }
}
