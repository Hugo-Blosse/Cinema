package zti.kino.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;

import zti.kino.controller.GlobalExceptionHandler.AuthorizationException;
import zti.kino.controller.GlobalExceptionHandler.BookingConflictException;
import zti.kino.controller.GlobalExceptionHandler.ResourceNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    // =========================================================================
    // 404 Not Found — ResourceNotFoundException
    // =========================================================================

    @Test
    void handleNotFound_shouldReturn404WithExceptionMessage() {
        ResourceNotFoundException ex = new ResourceNotFoundException("Movie not found");

        ResponseEntity<String> response = handler.handleNotFound(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isEqualTo("Movie not found");
    }

    @Test
    void handleNotFound_screeningNotFound_shouldReturn404() {
        ResourceNotFoundException ex = new ResourceNotFoundException("Screening not found");

        ResponseEntity<String> response = handler.handleNotFound(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isEqualTo("Screening not found");
    }

    @Test
    void handleNotFound_bookingNotFound_shouldReturn404() {
        ResourceNotFoundException ex = new ResourceNotFoundException("Booking not found");

        ResponseEntity<String> response = handler.handleNotFound(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isEqualTo("Booking not found");
    }

    // =========================================================================
    // 403 Forbidden — AuthorizationException i AccessDeniedException
    // =========================================================================

    @Test
    void handleForbidden_authorizationException_shouldReturn403WithExceptionMessage() {
        AuthorizationException ex = new AuthorizationException("You can only book for yourself");

        ResponseEntity<String> response = handler.handleForbidden(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isEqualTo("You can only book for yourself");
    }

    @Test
    void handleForbidden_accessDeniedException_shouldReturn403WithExceptionMessage() {
        AccessDeniedException ex = new AccessDeniedException("Access denied");

        ResponseEntity<String> response = handler.handleForbidden(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isEqualTo("Access denied");
    }

    // =========================================================================
    // 401 Unauthorized — AuthenticationException (Spring Security)
    // =========================================================================

    @Test
    void handleAuthenticationFailure_badCredentials_shouldReturn401WithGenericMessage() {
        BadCredentialsException ex = new BadCredentialsException("Bad credentials");

        ResponseEntity<String> response = handler.handleAuthenticationFailure(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isEqualTo("Invalid username or password.");
    }

    @Test
    void handleAuthenticationFailure_shouldReturnGenericMessageRegardlessOfInternalCause() {
        // Upewniamy się, że wewnętrzna przyczyna nie wycieka do klienta
        DisabledException ex = new DisabledException("User account is disabled");

        ResponseEntity<String> response = handler.handleAuthenticationFailure(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isEqualTo("Invalid username or password.");
        assertThat(response.getBody()).doesNotContain("disabled");
    }

    // =========================================================================
    // 409 Conflict — BookingConflictException
    // =========================================================================

    @Test
    void handleConflict_shouldReturn409WithExceptionMessage() {
        BookingConflictException ex = new BookingConflictException("Seat 5 in row 3 is already booked for this screening");

        ResponseEntity<String> response = handler.handleConflict(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isEqualTo("Seat 5 in row 3 is already booked for this screening");
    }

    // =========================================================================
    // 500 Internal Server Error — fallback dla RuntimeException
    // =========================================================================

    @Test
    void handleUnexpected_shouldReturn500WithGenericMessage() {
        RuntimeException ex = new RuntimeException("Coś poszło nie tak");

        ResponseEntity<String> response = handler.handleUnexpected(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isEqualTo("An unexpected error occurred. Please try again later.");
    }

    @Test
    void handleUnexpected_shouldReturnGenericMessageRegardlessOfInternalCause() {
        RuntimeException ex = new RuntimeException("org.hibernate.exception.JDBCConnectionException: connection refused");

        ResponseEntity<String> response = handler.handleUnexpected(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isEqualTo("An unexpected error occurred. Please try again later.");
        assertThat(response.getBody()).doesNotContain("hibernate");
        assertThat(response.getBody()).doesNotContain("JDBC");
    }

    @Test
    void handleUnexpected_nullMessage_shouldStillReturn500WithGenericMessage() {
        RuntimeException ex = new RuntimeException();

        ResponseEntity<String> response = handler.handleUnexpected(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isEqualTo("An unexpected error occurred. Please try again later.");
    }

    @Test
    void handleUnexpected_illegalArgumentException_shouldReturn500() {
        IllegalArgumentException ex = new IllegalArgumentException("Niepoprawny argument");

        ResponseEntity<String> response = handler.handleUnexpected(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isEqualTo("An unexpected error occurred. Please try again later.");
    }
}