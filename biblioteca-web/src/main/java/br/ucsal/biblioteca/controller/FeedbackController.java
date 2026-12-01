package br.ucsal.biblioteca.controller;

import br.ucsal.biblioteca.dto.feedback.FeedbackRequest;
import br.ucsal.biblioteca.entity.FeedbackRating;
import br.ucsal.biblioteca.exception.BusinessException;
import br.ucsal.biblioteca.security.AppUserPrincipal;
import br.ucsal.biblioteca.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @ModelAttribute("ratings")
    public FeedbackRating[] ratings() {
        return FeedbackRating.values();
    }

    @GetMapping("/feedback")
    public String form(@AuthenticationPrincipal AppUserPrincipal principal, Model model) {
        feedbackService.findByUser(principal.getId()).ifPresent(f -> model.addAttribute("myFeedback", f));
        model.addAttribute("form", new FeedbackRequest());
        return "feedback/form";
    }

    @PostMapping("/feedback")
    public String submit(@AuthenticationPrincipal AppUserPrincipal principal,
                         @Valid @ModelAttribute("form") FeedbackRequest form, BindingResult result,
                         RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "feedback/form";
        }
        try {
            feedbackService.submit(principal.getId(), form);
            redirect.addFlashAttribute("success", "Obrigado pela sua avaliação!");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/feedback";
    }

    @GetMapping("/admin/feedback")
    @PreAuthorize("hasRole('ADMIN')")
    public String all(Model model) {
        model.addAttribute("feedbacks", feedbackService.findAll());
        return "admin/feedback";
    }
}
