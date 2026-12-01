package br.ucsal.biblioteca.dto.feedback;

import br.ucsal.biblioteca.entity.FeedbackRating;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

public class FeedbackResponse {

    private String userName;
    private FeedbackRating rating;
    private String ratingLabel;
    private String comment;
    private Instant createdAt;

    /** Data local para exibição (o Thymeleaf não formata Instant sem fuso). */
    public LocalDate getCreatedDate() {
        return createdAt == null ? null : LocalDate.ofInstant(createdAt, ZoneId.systemDefault());
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public FeedbackRating getRating() {
        return rating;
    }

    public void setRating(FeedbackRating rating) {
        this.rating = rating;
    }

    public String getRatingLabel() {
        return ratingLabel;
    }

    public void setRatingLabel(String ratingLabel) {
        this.ratingLabel = ratingLabel;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
