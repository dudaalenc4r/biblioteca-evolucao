package br.ucsal.biblioteca.mapper;

import br.ucsal.biblioteca.dto.book.BookCreateRequest;
import br.ucsal.biblioteca.dto.book.BookResponse;
import br.ucsal.biblioteca.dto.book.BookUpdateRequest;
import br.ucsal.biblioteca.entity.Book;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface BookMapper {

    @Mapping(target = "statusLabel", expression = "java(book.getStatus() == null ? null : book.getStatus().getLabel())")
    BookResponse toResponse(Book book);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Book toEntity(BookCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    void updateEntity(BookUpdateRequest request, @MappingTarget Book book);

    /** Preenche o formulário de edição com os dados atuais. */
    BookUpdateRequest toUpdateRequest(Book book);
}
