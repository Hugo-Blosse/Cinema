package zti.kino.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import zti.kino.model.User;
import java.util.Optional;

/**
 * Dostęp do danych użytkowników.
 * <p>
 * Standardowe operacje CRUD pochodzą z {@link JpaRepository}. Dodatkowo wystawia
 * {@link #findByUsername(String)}, wykorzystywane przy logowaniu (kontroler
 * użytkowników) i przez Spring Security ({@code ApplicationConfig#userDetailsService()})
 * do wyszukiwania użytkownika po nazwie podczas uwierzytelniania.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Wyszukuje użytkownika po nazwie (unikalnej w systemie).
     *
     * @param username nazwa użytkownika
     * @return użytkownik o podanej nazwie, jeśli istnieje
     */
    Optional<User> findByUsername(String username);
}