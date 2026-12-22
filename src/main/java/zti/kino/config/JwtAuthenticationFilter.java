package zti.kino.config;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtr HTTP odpowiedzialny za uwierzytelnianie żądań na podstawie tokenu JWT.
 * <p>
 * Wykonywany dokładnie raz na każde żądanie (dzięki {@link OncePerRequestFilter}),
 * przed standardowym filtrem logowania formularzowego {@code UsernamePasswordAuthenticationFilter}
 * (zobacz konfigurację w {@link SecurityConfig}). Odczytuje nagłówek {@code Authorization},
 * waliduje token JWT i — jeśli jest poprawny — ustawia uwierzytelnionego użytkownika
 * w {@link SecurityContextHolder}, dzięki czemu kolejne warstwy aplikacji (np. kontrolery
 * zabezpieczone adnotacjami) traktują żądanie jako zalogowane.
 *
 * @see JwtService
 * @see SecurityConfig
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** Serwis odpowiedzialny za generowanie i walidację tokenów JWT. */
    private final JwtService jwtService;

    /** Serwis ładujący dane użytkownika na podstawie nazwy użytkownika odczytanej z tokenu. */
    private final UserDetailsService userDetailsService;

    /**
     * Przetwarza pojedyncze żądanie HTTP, próbując uwierzytelnić użytkownika na
     * podstawie tokenu JWT przesłanego w nagłówku {@code Authorization: Bearer <token>}.
     * <p>
     * Jeśli nagłówek nie jest obecny lub nie zaczyna się od prefiksu {@code "Bearer "},
     * żądanie jest przepuszczane dalej bez prób uwierzytelnienia (np. dla publicznych
     * endpointów). Jeśli token jest obecny, ale nieprawidłowy (uszkodzony, wygasły,
     * błędnie podpisany lub wskazujący na nieistniejącego użytkownika), kontekst
     * bezpieczeństwa jest czyszczony, a żądanie przechodzi dalej jako niezalogowane —
     * Spring Security samo zwróci odpowiedni status 401/403 dla chronionych endpointów.
     *
     * @param request     przetwarzane żądanie HTTP
     * @param response    odpowiedź HTTP
     * @param filterChain łańcuch filtrów, do którego przekazywane jest dalsze przetwarzanie
     * @throws ServletException w przypadku błędu przetwarzania żądania przez filtr
     * @throws IOException      w przypadku błędu wejścia/wyjścia podczas przetwarzania żądania
     */
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        final String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String jwt = authHeader.substring(7);

        try {
            final String username = jwtService.extractUsername(jwt);
            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = this.userDetailsService.loadUserByUsername(username);
                if (jwtService.isTokenValid(jwt, userDetails)) {
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );
                    authToken.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request)
                    );
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (JwtException | UsernameNotFoundException e) {
            // Token uszkodzony, wygasły, źle podpisany albo wskazujący na nieistniejącego
            // użytkownika — nie ustawiamy autentykacji i pozwalamy żądaniu przejść dalej
            // jako niezalogowane. Spring Security samo zwróci 401/403 dla chronionych
            // endpointów, zamiast wywalać się na nieobsłużony wyjątek (500), bo filtry HTTP
            // działają poza zasięgiem @RestControllerAdvice / GlobalExceptionHandler.
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
