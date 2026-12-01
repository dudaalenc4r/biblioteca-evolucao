package br.ucsal.biblioteca.mapper;

import br.ucsal.biblioteca.dto.user.UserResponse;
import br.ucsal.biblioteca.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {

    /** O hash da senha e o id do provedor não existem em {@link UserResponse}, então nunca saem daqui. */
    UserResponse toResponse(User user);
}
