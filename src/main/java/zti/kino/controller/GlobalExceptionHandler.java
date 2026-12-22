package zti.kino.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Global exception handler that maps application exceptions to appropriate HTTP responses.
 * Each business error is represented by a dedicated exception class so that the HTTP
 * status code accurately reflects the nature of the failure (404, 403, 409, 401, 500).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // -------------------------------------------------------------------------
    // 404 Not Found — zasób nie istnieje
    // -------------------------------------------------------------------------

    /**
     * Rzucany gdy encja (Film, Seans, Rezerwacja, Użytkownik) nie zostanie
     * znaleziona w bazie danych.
     * Przykład: "Movie not found", "Booking not found", "Screening not found".
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<String> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ex.getMessage());
    }

    // -------------------------------------------------------------------------
    // 403 Forbidden — uwierzytelniony użytkownik nie ma uprawnień do zasobu
    // -------------------------------------------------------------------------

    /**
     * Rzucany gdy zalogowany użytkownik próbuje wykonać operację na cudzym zasobie,
     * np. próbuje zarezerwować miejsca dla innego userId lub anulować cudzą rezerwację.
     * Przykład: "You can only book for yourself", "Access denied".
     */
    @ExceptionHandler({AccessDeniedException.class, AuthorizationException.class})
    public ResponseEntity<String> handleForbidden(RuntimeException ex) {
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ex.getMessage());
    }

    // -------------------------------------------------------------------------
    // 401 Unauthorized — brak lub niepoprawne dane uwierzytelniające
    // -------------------------------------------------------------------------

    /**
     * Rzucany przez Spring Security gdy dane logowania są niepoprawne
     * (zły login lub hasło) — AuthenticationException jest rzucany przez
     * AuthenticationManager (DaoAuthenticationProvider + BCrypt).
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<String> handleAuthenticationFailure(AuthenticationException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body("Invalid username or password.");
    }

    // -------------------------------------------------------------------------
    // 409 Conflict — naruszenie reguły biznesowej / konflikt stanu
    // -------------------------------------------------------------------------

    /**
     * Rzucany gdy miejsce jest już zarezerwowane na dany seans,
     * lub gdy nastąpi inny konflikt (np. próba duplikatu rezerwacji).
     * Przykład: "Seat X in row Y is already booked for this screening".
     */
    @ExceptionHandler(BookingConflictException.class)
    public ResponseEntity<String> handleConflict(BookingConflictException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ex.getMessage());
    }

    // -------------------------------------------------------------------------
    // 500 Internal Server Error — nieoczekiwany błąd techniczny
    // -------------------------------------------------------------------------

    /**
     * Fallback dla wszystkich nieobsłużonych RuntimeException.
     * Po wprowadzeniu dedykowanych klas wyjątków (ResourceNotFoundException,
     * AuthorizationException, BookingConflictException) tutaj powinny trafiać
     * wyłącznie prawdziwe błędy infrastruktury (np. problemy z bazą danych,
     * błędy serializacji itp.).
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleUnexpected(RuntimeException ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("An unexpected error occurred. Please try again later.");
    }

    // =========================================================================
    // Wewnętrzne klasy wyjątków domenowych
    // Można je przenieść do osobnych plików w pakiecie zti.kino.exception
    // =========================================================================

    /** Rzucany gdy szukana encja nie istnieje w bazie danych (HTTP 404). */
    public static class ResourceNotFoundException extends RuntimeException {
        public ResourceNotFoundException(String message) {
            super(message);
        }
    }

    /** Rzucany gdy uwierzytelniony użytkownik nie ma prawa do danej operacji (HTTP 403). */
    public static class AuthorizationException extends RuntimeException {
        public AuthorizationException(String message) {
            super(message);
        }
    }

    /** Rzucany gdy miejsce jest już zarezerwowane lub wystąpi inny konflikt biznesowy (HTTP 409). */
    public static class BookingConflictException extends RuntimeException {
        public BookingConflictException(String message) {
            super(message);
        }
    }
}
