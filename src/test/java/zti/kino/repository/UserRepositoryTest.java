package zti.kino.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import zti.kino.model.Role;
import zti.kino.model.User;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * @DataJpaTest podnosi tylko warstwę JPA + embedded H2 (mamy go w pom.xml jako runtime,
 * co wystarcza, bo Maven włącza zależności runtime do classpath testów). Każdy test jest
 * domyślnie owinięty w transakcję z rollbackiem, więc testy się nie zanieczyszczają.
 */
@DataJpaTest
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void findByUsername_shouldReturnUser_whenUsernameExists() {
        User user = User.builder()
                .username("johndoe")
                .password("hashedPassword")
                .email("john@example.com")
                .role(Role.USER)
                .build();
        userRepository.save(user);

        Optional<User> result = userRepository.findByUsername("johndoe");

        assertThat(result).isPresent();
        assertThat(result.get().getUsername()).isEqualTo("johndoe");
        assertThat(result.get().getEmail()).isEqualTo("john@example.com");
        assertThat(result.get().getRole()).isEqualTo(Role.USER);
    }

    @Test
    void findByUsername_shouldReturnEmpty_whenUsernameDoesNotExist() {
        Optional<User> result = userRepository.findByUsername("ghost");

        assertThat(result).isEmpty();
    }

    @Test
    void findByUsername_shouldBeCaseSensitiveByDefault() {
        User user = User.builder()
                .username("JohnDoe")
                .password("hashedPassword")
                .email("john2@example.com")
                .role(Role.USER)
                .build();
        userRepository.save(user);

        Optional<User> result = userRepository.findByUsername("johndoe");

        // H2 domyślnie porównuje String z rozróżnianiem wielkości liter.
        // Jeśli ten test Ci nie przejdzie na produkcyjnej bazie, oznacza to,
        // że kolacja bazy jest case-insensitive — warto to ujednolicić.
        assertThat(result).isEmpty();
    }

    @Test
    void save_shouldPersistUserWithGeneratedId() {
        User user = User.builder()
                .username("newuser")
                .password("hashedPassword")
                .email("new@example.com")
                .role(Role.USER)
                .build();

        User saved = userRepository.save(user);

        assertThat(saved.getId()).isNotNull();
    }

    @Test
    void usernameUniqueConstraint_shouldBeEnforced() {
        User user1 = User.builder()
                .username("duplicate")
                .password("pw1")
                .email("a@example.com")
                .role(Role.USER)
                .build();
        userRepository.save(user1);
        userRepository.flush();

        User user2 = User.builder()
                .username("duplicate")
                .password("pw2")
                .email("b@example.com")
                .role(Role.USER)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
            userRepository.save(user2);
            userRepository.flush(); // wymuszamy zapis, by złapać naruszenie constraintu od razu
        });
    }

    @Test
    void emailUniqueConstraint_shouldBeEnforced() {
        User user1 = User.builder()
                .username("user1")
                .password("pw1")
                .email("same@example.com")
                .role(Role.USER)
                .build();
        userRepository.save(user1);
        userRepository.flush();

        User user2 = User.builder()
                .username("user2")
                .password("pw2")
                .email("same@example.com")
                .role(Role.USER)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
            userRepository.save(user2);
            userRepository.flush();
        });
    }
}
