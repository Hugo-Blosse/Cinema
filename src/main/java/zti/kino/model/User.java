package zti.kino.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Użytkownik systemu — zarówno zwykły klient kina, jak i administrator (rozróżniane
 * przez pole {@link #role}).
 * <p>
 * Implementuje {@link UserDetails}, więc jest bezpośrednio używany przez Spring Security
 * jako reprezentacja zalogowanego użytkownika ({@code Authentication#getPrincipal()}).
 * Metody {@code isAccountNonExpired}, {@code isAccountNonLocked},
 * {@code isCredentialsNonExpired}, {@code isEnabled} zawsze zwracają {@code true} —
 * to celowe uproszczenie, bo aplikacja nie implementuje blokowania ani wygasania kont.
 * <p>
 * Pole {@link #password} jest oznaczone {@link JsonIgnore}, żeby hash hasła nigdy nie
 * trafił do odpowiedzi JSON (np. gdy {@code User} jest zagnieżdżony w {@link Booking}
 * zwracanym przez API). {@code equals}/{@code hashCode} są ograniczone do {@link #id}
 * ({@code @EqualsAndHashCode(of = "id")}), co jest bezpieczniejsze dla encji JPA niż
 * porównywanie po wszystkich polach (domyślne zachowanie {@code @Data}).
 */
@Entity
@Table(name = "users")
@Data
@EqualsAndHashCode(of = "id")
@ToString(exclude = "password")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User implements UserDetails {

    /** Unikalny identyfikator użytkownika, generowany przez bazę danych. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nazwa użytkownika używana do logowania; musi być unikalna. */
    @Column(nullable = false, unique = true)
    private String username;

    /** Hash hasła (BCrypt). Nigdy nie jest serializowany do JSON ({@link JsonIgnore}). */
    @Column(nullable = false)
    @JsonIgnore
    private String password;

    /** Adres e-mail użytkownika; musi być unikalny. */
    @Column(nullable = false, unique = true)
    private String email;

    /** Rola użytkownika decydująca o uprawnieniach w systemie. */
    @Enumerated(EnumType.STRING)
    private Role role;

    /**
     * Mapuje rolę użytkownika na pojedyncze uprawnienie Spring Security w formacie
     * {@code ROLE_<NAZWA_ROLI>} (np. {@code ROLE_ADMIN}), wymagane przez
     * {@code hasRole(...)} w {@code @PreAuthorize}.
     *
     * @return kolekcja z jednym uprawnieniem odpowiadającym {@link #role}
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    /**
     * Czy konto nie wygasło. Zawsze {@code true} — aplikacja nie implementuje
     * mechanizmu wygasania kont.
     *
     * @return zawsze {@code true}
     */
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    /**
     * Czy konto nie jest zablokowane. Zawsze {@code true} — aplikacja nie implementuje
     * blokowania kont (np. po nieudanych logowaniach).
     *
     * @return zawsze {@code true}
     */
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    /**
     * Czy dane uwierzytelniające (hasło) nie wygasły. Zawsze {@code true} — aplikacja
     * nie wymusza okresowej zmiany hasła.
     *
     * @return zawsze {@code true}
     */
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * Czy konto jest aktywne. Zawsze {@code true} — aplikacja nie implementuje
     * deaktywacji kont.
     *
     * @return zawsze {@code true}
     */
    @Override
    public boolean isEnabled() {
        return true;
    }
}