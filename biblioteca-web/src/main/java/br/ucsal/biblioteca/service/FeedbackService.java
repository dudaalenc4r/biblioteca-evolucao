package br.ucsal.biblioteca.service;

import br.ucsal.biblioteca.dto.feedback.FeedbackRequest;
import br.ucsal.biblioteca.dto.feedback.FeedbackResponse;
import br.ucsal.biblioteca.entity.Feedback;
import br.ucsal.biblioteca.entity.User;
import br.ucsal.biblioteca.exception.BusinessException;
import br.ucsal.biblioteca.exception.ResourceNotFoundException;
import br.ucsal.biblioteca.mapper.FeedbackMapper;
import br.ucsal.biblioteca.repository.FeedbackRepository;
import br.ucsal.biblioteca.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

/** Avaliação da biblioteca: uma por leitor, como no legado. */
@Service
@Transactional(readOnly = true)
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final UserRepository userRepository;
    private final FeedbackMapper feedbackMapper;

    public FeedbackService(FeedbackRepository feedbackRepository, UserRepository userRepository,
                           FeedbackMapper feedbackMapper) {
        this.feedbackRepository = feedbackRepository;
        this.userRepository = userRepository;
        this.feedbackMapper = feedbackMapper;
    }

    @Transactional
    public FeedbackResponse submit(Long userId, FeedbackRequest request) {
        if (feedbackRepository.existsByUserId(userId)) {
            throw new BusinessException("Você já enviou sua avaliação. Obrigado!");
        }
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Usuário", userId));
        Feedback feedback = feedbackMapper.toEntity(request);
        feedback.setUser(user);
        feedback.setComment(StringUtils.hasText(request.getComment()) ? request.getComment().trim() : null);
        try {
            return feedbackMapper.toResponse(feedbackRepository.saveAndFlush(feedback));
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("Você já enviou sua avaliação. Obrigado!");
        }
    }

    public Optional<FeedbackResponse> findByUser(Long userId) {
        return feedbackRepository.findByUserId(userId).map(feedbackMapper::toResponse);
    }

    public List<FeedbackResponse> findAll() {
        return feedbackRepository.findAllByOrderByCreatedAtDesc().stream().map(feedbackMapper::toResponse).toList();
    }
}
