package br.ucsal.biblioteca.mapper;

import br.ucsal.biblioteca.dto.user.UserResponse;
import br.ucsal.biblioteca.entity.AuthProvider;
import br.ucsal.biblioteca.entity.Role;
import br.ucsal.biblioteca.entity.User;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.lang.reflect.Field;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class UserMapperTest {

    private final UserMapper mapper = Mappers.getMapper(UserMapper.class);

    @Test
    void respostaNaoTemCamposSensiveis() {
        assertThat(Arrays.stream(UserResponse.class.getDeclaredFields()).map(Field::getName))
                .noneMatch(name -> name.toLowerCase().contains("password"))
                .doesNotContain("providerId", "legacyCustomerId");
    }

    @Test
    void mapeiaDadosPublicosDoUsuario() {
        User user = new User();
        user.setId(5L);
        user.setName("Ana");
        user.setEmail("ana@exemplo.com");
        user.setPasswordHash("$2a$12$hash-que-nao-pode-vazar");
        user.setRole(Role.ADMIN);
        user.setProvider(AuthProvider.GITHUB);
        user.setProviderId("123");

        UserResponse response = mapper.toResponse(user);

        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getEmail()).isEqualTo("ana@exemplo.com");
        assertThat(response.getRole()).isEqualTo(Role.ADMIN);
        assertThat(response.getProvider()).isEqualTo(AuthProvider.GITHUB);
        assertThat(response.isEnabled()).isTrue();
    }
}
