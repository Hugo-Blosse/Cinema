package zti.kino.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

/**
 * Główna konfiguracja Spring Security dla aplikacji.
 * <p>
 * Definiuje łańcuch filtrów bezpieczeństwa ({@link SecurityFilterChain}), reguły
 * autoryzacji poszczególnych endpointów, politykę sesji (bezstanowa, oparta o JWT)
 * oraz konfigurację CORS. Adnotacja {@link EnableMethodSecurity} pozwala dodatkowo
 * zabezpieczać metody serwisów/kontrolerów na poziomie kodu (np. adnotacjami
 * {@code @PreAuthorize}).
 *
 * @see JwtAuthenticationFilter
 * @see ApplicationConfig
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    /** Filtr weryfikujący tokeny JWT, dołączany przed standardowym filtrem logowania. */
    private final JwtAuthenticationFilter jwtAuthFilter;

    /** Dostawca uwierzytelniania oparty o dane użytkownika z bazy danych (zob. {@link ApplicationConfig}). */
    private final AuthenticationProvider authenticationProvider;

    /**
     * Konfiguruje główny łańcuch filtrów bezpieczeństwa HTTP aplikacji.
     * <p>
     * Najważniejsze ustawienia:
     * <ul>
     *     <li>włączone CORS zgodnie z konfiguracją z {@link #corsConfigurationSource()},</li>
     *     <li>wyłączona ochrona CSRF (niepotrzebna przy bezstanowym API opartym o JWT),</li>
     *     <li>publicznie dostępne endpointy logowania, rejestracji, konsoli H2 oraz
     *         WebSocketa, a także odczyt (GET) filmów, seansów, miejsc i rezerwacji
     *         dla danego seansu — pozostałe żądania wymagają uwierzytelnienia,</li>
     *     <li>polityka sesji ustawiona na {@link SessionCreationPolicy#STATELESS}
     *         (brak sesji HTTP — uwierzytelnianie wyłącznie na podstawie tokenu JWT),</li>
     *     <li>filtr {@link JwtAuthenticationFilter} dodany przed standardowym filtrem
     *         {@code UsernamePasswordAuthenticationFilter},</li>
     *     <li>wyłączona ochrona {@code X-Frame-Options}, aby umożliwić działanie
     *         konsoli H2 osadzonej w ramce (iframe).</li>
     * </ul>
     *
     * @param http obiekt konfiguracyjny bezpieczeństwa HTTP dostarczany przez Spring Security
     * @return zbudowany {@link SecurityFilterChain}
     * @throws Exception jeśli budowa łańcucha filtrów się nie powiedzie
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/", "/index.html", "/favicon.svg",
                                "/assets/**", "/*.js", "/*.css",
                                "/api/users/register",
                                "/api/users/login"
                        ).permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET,
                                "/api/movies/**",
                                "/api/screenings/**",
                                "/api/seats/**",
                                "/api/bookings/screening/**",
                                "/cinema-websocket/**"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider)
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .headers(headers -> headers.frameOptions(frame -> frame.disable())); // For H2 console

        return http.build();
    }

    /**
     * Konfiguruje politykę CORS (Cross-Origin Resource Sharing) dla aplikacji.
     * <p>
     * Zezwala na żądania wyłącznie z frontendu deweloperskiego uruchomionego pod
     * adresami {@code http://localhost:5173} oraz {@code http://127.0.0.1:5173},
     * dla metod GET, POST, PUT, DELETE i OPTIONS, z nagłówkami {@code Authorization}
     * i {@code Content-Type} oraz z obsługą poświadczeń (np. ciasteczek/nagłówka
     * autoryzacji). Konfiguracja jest stosowana do wszystkich ścieżek ({@code /**}).
     *
     * @return źródło konfiguracji CORS wykorzystywane przez {@link #securityFilterChain(HttpSecurity)}
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList(
                "http://localhost:5173", "http://127.0.0.1:5173",
                "http://localhost:8080", "http://127.0.0.1:8080"
        ));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
