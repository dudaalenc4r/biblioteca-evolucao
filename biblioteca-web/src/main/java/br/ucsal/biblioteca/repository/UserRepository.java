package br.ucsal.biblioteca.repository;

import br.ucsal.biblioteca.entity.AuthProvider;
import br.ucsal.biblioteca.entity.Role;
import br.ucsal.biblioteca.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByProviderAndProviderId(AuthProvider provider, String providerId);

    long countByRole(Role role);

    List<User> findAllByOrderByNameAsc();
}
