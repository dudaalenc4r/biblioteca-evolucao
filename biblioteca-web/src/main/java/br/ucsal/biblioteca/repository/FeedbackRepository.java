package br.ucsal.biblioteca.repository;

import br.ucsal.biblioteca.entity.Feedback;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    boolean existsByUserId(Long userId);

    @EntityGraph(attributePaths = "user")
    Optional<Feedback> findByUserId(Long userId);

    @EntityGraph(attributePaths = "user")
    List<Feedback> findAllByOrderByCreatedAtDesc();
}
