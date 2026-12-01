package br.ucsal.biblioteca.mapper;

import br.ucsal.biblioteca.dto.feedback.FeedbackRequest;
import br.ucsal.biblioteca.dto.feedback.FeedbackResponse;
import br.ucsal.biblioteca.entity.Feedback;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface FeedbackMapper {

    @Mapping(target = "userName", source = "user.name")
    @Mapping(target = "ratingLabel", expression = "java(feedback.getRating() == null ? null : feedback.getRating().getLabel())")
    FeedbackResponse toResponse(Feedback feedback);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Feedback toEntity(FeedbackRequest request);
}
