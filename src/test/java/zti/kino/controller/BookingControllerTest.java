package zti.kino.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import zti.kino.config.CinemaWebSocketHandler;
import zti.kino.model.Booking;
import zti.kino.model.Role;
import zti.kino.model.Screening;
import zti.kino.model.Seat;
import zti.kino.model.User;
import zti.kino.repository.BookingRepository;
import zti.kino.repository.ScreeningRepository;
import zti.kino.repository.SeatRepository;
import zti.kino.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingControllerTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private UserRepository userRepository;
    @Mock private ScreeningRepository screeningRepository;
    @Mock private SeatRepository seatRepository;
    @Mock private CinemaWebSocketHandler webSocketHandler;
    @Mock private Authentication authentication;

    @InjectMocks
    private BookingController bookingController;

    private User regularUser;
    private User adminUser;
    private Screening screening;
    private Seat seatA;
    private Seat seatB;

    @BeforeEach
    void setUp() {
        regularUser = User.builder().id(1L).username("john").role(Role.USER).build();
        adminUser = User.builder().id(99L).username("admin").role(Role.ADMIN).build();
        screening = Screening.builder().id(5L).build();
        seatA = Seat.builder().id(10L).build();
        seatB = Seat.builder().id(11L).build();
    }

    // ---------- createBooking ----------

    @Test
    void createBooking_shouldSucceed_whenSeatsAreFree() {
        when(authentication.getPrincipal()).thenReturn(regularUser);
        when(userRepository.findById(1L)).thenReturn(Optional.of(regularUser));
        when(screeningRepository.findById(5L)).thenReturn(Optional.of(screening));
        when(seatRepository.findAllById(List.of(10L, 11L))).thenReturn(List.of(seatA, seatB));
        when(bookingRepository.findAll()).thenReturn(List.of()); // brak istniejących rezerwacji
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        Booking result = bookingController.createBooking(1L, 5L, List.of(10L, 11L), authentication);

        assertThat(result.getUser()).isEqualTo(regularUser);
        assertThat(result.getScreening()).isEqualTo(screening);
        assertThat(result.getSeats()).containsExactly(seatA, seatB);
        assertThat(result.getStatus()).isEqualTo("CONFIRMED");

        verify(webSocketHandler).broadcast("UPDATE_SEATS:5");
    }

    @Test
    void createBooking_shouldThrow_whenBookingForAnotherUser() {
        when(authentication.getPrincipal()).thenReturn(regularUser);

        assertThatThrownBy(() -> bookingController.createBooking(2L, 5L, List.of(10L), authentication))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("You can only book for yourself");

        verifyNoInteractions(bookingRepository, screeningRepository, webSocketHandler);
    }

    @Test
    void createBooking_shouldThrow_whenSeatAlreadyBooked() {
        Booking existingBooking = Booking.builder()
                .screening(screening)
                .seats(List.of(seatA))
                .build();

        when(authentication.getPrincipal()).thenReturn(regularUser);
        when(userRepository.findById(1L)).thenReturn(Optional.of(regularUser));
        when(screeningRepository.findById(5L)).thenReturn(Optional.of(screening));
        when(seatRepository.findAllById(List.of(10L))).thenReturn(List.of(seatA));
        when(bookingRepository.findAll()).thenReturn(List.of(existingBooking));

        assertThatThrownBy(() -> bookingController.createBooking(1L, 5L, List.of(10L), authentication))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("One or more selected seats are already booked");

        verify(bookingRepository, never()).save(any());
        verifyNoInteractions(webSocketHandler);
    }

    // ---------- getBookingById ----------

    @Test
    void getBookingById_shouldReturnBooking_whenOwnerRequests() {
        Booking booking = Booking.builder().id(100L).user(regularUser).screening(screening).build();
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(booking));
        when(authentication.getPrincipal()).thenReturn(regularUser);

        Booking result = bookingController.getBookingById(100L, authentication);

        assertThat(result).isEqualTo(booking);
    }

    @Test
    void getBookingById_shouldReturnBooking_whenAdminRequests() {
        Booking booking = Booking.builder().id(100L).user(regularUser).screening(screening).build();
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(booking));
        when(authentication.getPrincipal()).thenReturn(adminUser);

        Booking result = bookingController.getBookingById(100L, authentication);

        assertThat(result).isEqualTo(booking);
    }

    @Test
    void getBookingById_shouldThrowAccessDenied_whenNotOwnerNorAdmin() {
        User otherUser = User.builder().id(2L).role(Role.USER).build();
        Booking booking = Booking.builder().id(100L).user(regularUser).screening(screening).build();
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(booking));
        when(authentication.getPrincipal()).thenReturn(otherUser);

        assertThatThrownBy(() -> bookingController.getBookingById(100L, authentication))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Access denied");
    }

    @Test
    void getBookingById_shouldThrow_whenBookingNotFound() {
        when(bookingRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingController.getBookingById(404L, authentication))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Booking not found");
    }

    // ---------- getUserBookings ----------

    @Test
    void getUserBookings_shouldReturnBookings_whenOwnerRequests() {
        when(authentication.getPrincipal()).thenReturn(regularUser);
        when(bookingRepository.findByUserId(1L)).thenReturn(List.of());

        List<Booking> result = bookingController.getUserBookings(1L, authentication);

        assertThat(result).isEmpty();
        verify(bookingRepository).findByUserId(1L);
    }

    @Test
    void getUserBookings_shouldReturnBookings_whenAdminRequests() {
        when(authentication.getPrincipal()).thenReturn(adminUser);
        when(bookingRepository.findByUserId(1L)).thenReturn(List.of());

        List<Booking> result = bookingController.getUserBookings(1L, authentication);

        assertThat(result).isEmpty();
    }

    @Test
    void getUserBookings_shouldThrowAccessDenied_whenNotOwnerNorAdmin() {
        User otherUser = User.builder().id(2L).role(Role.USER).build();
        when(authentication.getPrincipal()).thenReturn(otherUser);

        assertThatThrownBy(() -> bookingController.getUserBookings(1L, authentication))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Access denied");

        verify(bookingRepository, never()).findByUserId(any());
    }

    // ---------- getAllBookings ----------
    // Uwaga: @PreAuthorize("hasRole('ADMIN')") jest egzekwowane przez Spring AOP/Security,
    // nie jest widoczne w czystym teście jednostkowym wołającym metodę bezpośrednio.
    // Aby przetestować samą autoryzację, potrzebny jest @WebMvcTest z kontekstem security.

    @Test
    void getAllBookings_shouldReturnAllBookingsFromRepository() {
        Booking booking = Booking.builder().id(1L).build();
        when(bookingRepository.findAll()).thenReturn(List.of(booking));

        List<Booking> result = bookingController.getAllBookings();

        assertThat(result).containsExactly(booking);
    }

    // ---------- updateBooking ----------

    @Test
    void updateBooking_shouldUpdateStatusAndBroadcast_whenOwnerRequests() {
        Booking booking = Booking.builder().id(100L).user(regularUser).screening(screening).status("CONFIRMED").build();
        Booking details = Booking.builder().status("CANCELLED").build();

        when(bookingRepository.findById(100L)).thenReturn(Optional.of(booking));
        when(authentication.getPrincipal()).thenReturn(regularUser);
        when(bookingRepository.save(booking)).thenReturn(booking);

        Booking result = bookingController.updateBooking(100L, details, authentication);

        assertThat(result.getStatus()).isEqualTo("CANCELLED");
        verify(webSocketHandler).broadcast("UPDATE_SEATS:5");
    }

    @Test
    void updateBooking_shouldThrowAccessDenied_whenNotOwnerNorAdmin() {
        User otherUser = User.builder().id(2L).role(Role.USER).build();
        Booking booking = Booking.builder().id(100L).user(regularUser).screening(screening).build();
        Booking details = Booking.builder().status("CANCELLED").build();

        when(bookingRepository.findById(100L)).thenReturn(Optional.of(booking));
        when(authentication.getPrincipal()).thenReturn(otherUser);

        assertThatThrownBy(() -> bookingController.updateBooking(100L, details, authentication))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Access denied");

        verify(bookingRepository, never()).save(any());
        verifyNoInteractions(webSocketHandler);
    }

    @Test
    void updateBooking_shouldThrow_whenBookingNotFound() {
        Booking details = Booking.builder().status("CANCELLED").build();
        when(bookingRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingController.updateBooking(404L, details, authentication))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Booking not found");
    }

    // ---------- deleteBooking ----------

    @Test
    void deleteBooking_shouldDeleteAndBroadcast_whenOwnerRequests() {
        Booking booking = Booking.builder().id(100L).user(regularUser).screening(screening).build();
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(booking));
        when(authentication.getPrincipal()).thenReturn(regularUser);

        bookingController.deleteBooking(100L, authentication);

        verify(bookingRepository).deleteById(100L);
        verify(webSocketHandler).broadcast("UPDATE_SEATS:5");
    }

    @Test
    void deleteBooking_shouldDoNothingSilently_whenBookingDoesNotExist() {
        when(bookingRepository.findById(404L)).thenReturn(Optional.empty());

        bookingController.deleteBooking(404L, authentication);

        verify(bookingRepository, never()).deleteById(any());
        verifyNoInteractions(webSocketHandler);
    }

    @Test
    void deleteBooking_shouldThrowAccessDenied_whenNotOwnerNorAdmin() {
        User otherUser = User.builder().id(2L).role(Role.USER).build();
        Booking booking = Booking.builder().id(100L).user(regularUser).screening(screening).build();
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(booking));
        when(authentication.getPrincipal()).thenReturn(otherUser);

        assertThatThrownBy(() -> bookingController.deleteBooking(100L, authentication))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Access denied");

        verify(bookingRepository, never()).deleteById(any());
    }

    // ---------- getBookedSeatIds ----------

    @Test
    void getBookedSeatIds_shouldReturnOnlySeatsForGivenScreening() {
        Screening otherScreening = Screening.builder().id(6L).build();
        Booking bookingForThisScreening = Booking.builder()
                .screening(screening)
                .seats(List.of(seatA, seatB))
                .build();
        Booking bookingForOtherScreening = Booking.builder()
                .screening(otherScreening)
                .seats(List.of(Seat.builder().id(20L).build()))
                .build();

        when(bookingRepository.findAll()).thenReturn(List.of(bookingForThisScreening, bookingForOtherScreening));

        List<Long> result = bookingController.getBookedSeatIds(5L);

        assertThat(result).containsExactlyInAnyOrder(10L, 11L);
    }

    @Test
    void getBookedSeatIds_shouldReturnEmptyList_whenNoBookingsForScreening() {
        when(bookingRepository.findAll()).thenReturn(List.of());

        List<Long> result = bookingController.getBookedSeatIds(5L);

        assertThat(result).isEmpty();
    }
}
