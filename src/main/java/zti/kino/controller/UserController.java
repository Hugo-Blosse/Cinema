package zti.kino.controller;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import zti.kino.config.JwtService;
import zti.kino.model.Role;
import zti.kino.model.User;
import zti.kino.repository.UserRepository;

/**
 * Kontroler REST do rejestracji i logowania użytkowników.
 * <p>
 * Oba endpointy są publiczne (patrz {@code SecurityConfig}). Logowanie i rejestracja
 * zwracają token JWT, który klient musi dołączać w nagłówku
 * {@code Authorization: Bearer <token>} przy wszystkich kolejnych żądaniach do
 * chronionych endpointów. Aplikacja jest bezstanowa
 * ({@code SessionCreationPolicy.STATELESS}) — nie ma sesji ani osobnego endpointu
 * wylogowania; "wylogowanie" oznacza po stronie klienta po prostu odrzucenie
 * przechowywanego tokenu.
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    /**
     * Rejestruje nowego użytkownika z rolą {@link Role#USER} i od razu zwraca dla niego
     * token JWT (rejestracja automatycznie loguje użytkownika).
     * <p>
     * Hasło jest hashowane przed zapisem do bazy ({@link PasswordEncoder}).
     *
     * @param request dane rejestracyjne (nazwa użytkownika, e-mail, hasło w postaci jawnej)
     * @return token JWT, ID i rola nowo utworzonego użytkownika
     */
    @PostMapping("/register")
    public ResponseEntity<AuthenticationResponse> register(@RequestBody RegisterRequest request) {
        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .role(Role.USER)
                .build();
        userRepository.save(user);
        String jwtToken = jwtService.generateToken(user);
        return ResponseEntity.ok(AuthenticationResponse.builder()
                .token(jwtToken)
                .userId(user.getId())
                .role(user.getRole().name())
                .build());
    }

    /**
     * Loguje istniejącego użytkownika i zwraca dla niego token JWT.
     * <p>
     * Uwierzytelnienie odbywa się przez {@link AuthenticationManager}, który deleguje
     * do skonfigurowanego {@code AuthenticationProvider} (BCrypt + {@code UserDetailsService}).
     *
     * @param request nazwa użytkownika i hasło w postaci jawnej
     * @return token JWT, ID i rola zalogowanego użytkownika
     * @throws AuthenticationException jeśli dane logowania są nieprawidłowe
     */
    @PostMapping("/login")
    public ResponseEntity<AuthenticationResponse> authenticate(@RequestBody AuthenticationRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );
        User user = userRepository.findByUsername(request.getUsername()).orElseThrow();
        String jwtToken = jwtService.generateToken(user);
        return ResponseEntity.ok(AuthenticationResponse.builder()
                .token(jwtToken)
                .userId(user.getId())
                .role(user.getRole().name())
                .build());
    }

    /**
     * Odpowiedź zwracana po udanej rejestracji lub logowaniu — zawiera token JWT
     * potrzebny do uwierzytelniania kolejnych żądań.
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AuthenticationResponse {
        private String token;
        private Long userId;
        private String role;
    }

    /** Dane wejściowe żądania rejestracji nowego użytkownika. */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RegisterRequest {
        private String username;
        private String email;
        private String password;
    }

    /** Dane wejściowe żądania logowania. */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AuthenticationRequest {
        private String username;
        private String password;
    }
}
