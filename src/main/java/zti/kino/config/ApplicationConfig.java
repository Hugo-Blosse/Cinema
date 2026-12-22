package zti.kino.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import zti.kino.repository.UserRepository;

/**
 * Konfiguracja podstawowych komponentów uwierzytelniania Spring Security.
 * <p>
 * Definiuje fasolki (beany) odpowiedzialne za wyszukiwanie użytkowników w bazie danych,
 * weryfikację ich danych logowania oraz haszowanie haseł. Te komponenty są następnie
 * wykorzystywane m.in. przez {@link SecurityConfig} oraz {@link JwtAuthenticationFilter}
 * do budowy łańcucha filtrów bezpieczeństwa opartego o tokeny JWT.
 *
 * @see SecurityConfig
 * @see JwtAuthenticationFilter
 */
@Configuration
@RequiredArgsConstructor
public class ApplicationConfig {

    /** Repozytorium użytkowników wykorzystywane do wyszukiwania konta po nazwie użytkownika. */
    private final UserRepository userRepository;

    /**
     * Tworzy implementację {@link UserDetailsService}, która odnajduje użytkownika
     * w bazie danych na podstawie nazwy użytkownika.
     *
     * @return implementacja {@link UserDetailsService} oparta o {@link UserRepository}
     * @throws UsernameNotFoundException jeśli użytkownik o podanej nazwie nie istnieje
     */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    /**
     * Tworzy dostawcę uwierzytelniania opartego o dane z bazy danych (DAO).
     * <p>
     * Łączy {@link #userDetailsService()} z {@link #passwordEncoder()}, dzięki czemu
     * Spring Security może porównywać hasło podane przez użytkownika z jego zahaszowaną
     * wersją zapisaną w bazie danych.
     *
     * @return skonfigurowany {@link AuthenticationProvider}
     */
    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService());
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    /**
     * Udostępnia domyślny {@link AuthenticationManager} skonfigurowany przez Spring
     * Security, wykorzystywany m.in. podczas procesu logowania (uwierzytelniania
     * nazwy użytkownika i hasła).
     *
     * @param config domyślna konfiguracja uwierzytelniania dostarczana przez Spring Security
     * @return aktywny {@link AuthenticationManager}
     * @throws Exception jeśli menedżer uwierzytelniania nie może zostać utworzony
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * Tworzy koder haseł wykorzystujący algorytm BCrypt.
     * <p>
     * Używany zarówno przy rejestracji/inicjalizacji użytkowników (haszowanie hasła),
     * jak i przy logowaniu (weryfikacja podanego hasła z zahaszowaną wersją).
     *
     * @return instancja {@link PasswordEncoder} oparta o {@link BCryptPasswordEncoder}
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
