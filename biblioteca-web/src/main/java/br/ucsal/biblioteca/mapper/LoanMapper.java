package br.ucsal.biblioteca.mapper;

import br.ucsal.biblioteca.dto.loan.LoanResponse;
import br.ucsal.biblioteca.entity.Loan;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface LoanMapper {

    @Mapping(target = "bookId", source = "book.id")
    @Mapping(target = "bookCode", source = "book.code")
    @Mapping(target = "bookTitle", source = "book.title")
    @Mapping(target = "userName", source = "user.name")
    @Mapping(target = "userEmail", source = "user.email")
    @Mapping(target = "currentFine", ignore = true)   // calculado pelo serviço, depende da data de hoje
    @Mapping(target = "overdue", ignore = true)
    LoanResponse toResponse(Loan loan);
}
