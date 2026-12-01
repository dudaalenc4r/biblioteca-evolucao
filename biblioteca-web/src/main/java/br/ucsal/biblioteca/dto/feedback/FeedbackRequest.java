package br.ucsal.biblioteca.dto.feedback;

import br.ucsal.biblioteca.entity.FeedbackRating;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Avaliação enviada pelo leitor. */
public class FeedbackRequest {

    @NotNull(message = "Escolha uma avaliação.")
    private FeedbackRating rating;

    @Size(max = 500, message = "O comentário pode ter no máximo 500 caracteres.")
    private String comment;

    public FeedbackRating getRating() {
        return rating;
    }

    public void setRating(FeedbackRating rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
