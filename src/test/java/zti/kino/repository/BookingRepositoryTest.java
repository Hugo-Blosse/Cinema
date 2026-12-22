package zti.kino.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import zti.kino.model.Booking;
import zti.kino.model.Movie;
import zti.kino.model.Role;
import zti.kino.model.Screening;
import zti.kino.model.Seat;
import zti.kino.model.User;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
class BookingRepositoryTest {

    @Autowired private BookingRepository bookingRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private MovieRepository movieRepository;
    @Autowired private ScreeningRepository screeningRepository;
    @Autowired private SeatRepository seatRepository;

    private User user1;
    private User user2;
    private Screening screening;
    private Seat seatA;
    private Seat seatB;

    @BeforeEach
    void setUp() {
        user1 = userRepository.save(User.builder()
                .username("john").password("pw").email("john@example.com").role(Role.USER).build());
        user2 = userRepository.save(User.builder()
                .username("anna").password("pw").email("anna@example.com").role(Role.USER).build());

        Movie movie = movieRepository.save(Movie.builder().title("Incepcja").build());
        screening = screeningRepository.save(Screening.builder()
                .movie(movie).startTime(LocalDateTime.now().plusHours(2)).price(25.0).build());

        seatA = seatRepository.save(Seat.builder().rowNumber(1).seatNumber(1).build());
        seatB = seatRepository.save(Seat.builder().rowNumber(1).seatNumber(2).build());
    }

    @Test
    void findByUserId_shouldReturnOnlyBookingsForThatUser() {
        Booking b1 = bookingRepository.save(Booking.builder()
                .user(user1).screening(screening).seats(List.of(seatA))
                .bookingTime(LocalDateTime.now()).status("CONFIRMED").build());
        bookingRepository.save(Booking.builder()
                .user(user2).screening(screening).seats(List.of(seatB))
                .bookingTime(LocalDateTime.now()).status("CONFIRMED").build());

        List<Booking> result = bookingRepository.findByUserId(user1.getId());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(b1.getId());
    }

    @Test
    void findByUserId_shouldReturnEmptyList_whenUserHasNoBookings() {
        List<Booking> result = bookingRepository.findByUserId(user2.getId());

        assertThat(result).isEmpty();
    }

    @Test
    void findByUserId_shouldReturnEmptyList_whenUserIdDoesNotExist() {
        List<Booking> result = bookingRepository.findByUserId(9999L);

        assertThat(result).isEmpty();
    }

    @Test
    void save_shouldPersistBookingWithSeatsViaJoinTable() {
        Booking booking = bookingRepository.save(Booking.builder()
                .user(user1).screening(screening).seats(List.of(seatA, seatB))
                .bookingTime(LocalDateTime.now()).status("CONFIRMED").build());

        Booking reloaded = bookingRepository.findById(booking.getId()).orElseThrow();

        assertThat(reloaded.getSeats()).extracting(Seat::getId)
                .containsExactlyInAnyOrder(seatA.getId(), seatB.getId());
    }

    @Test
    void save_shouldEnforceNotNullUser() {
        Booking booking = Booking.builder()
                .screening(screening)
                .bookingTime(LocalDateTime.now())
                .status("CONFIRMED")
                .build(); // brak user -> kolumna user_id jest NOT NULL

        assertThrows(DataIntegrityViolationException.class, () -> {
            bookingRepository.save(booking);
            bookingRepository.flush();
        });
    }

    @Test
    void save_shouldEnforceNotNullScreening() {
        Booking booking = Booking.builder()
                .user(user1)
                .bookingTime(LocalDateTime.now())
                .status("CONFIRMED")
                .build(); // brak screening -> kolumna screening_id jest NOT NULL

        assertThrows(DataIntegrityViolationException.class, () -> {
            bookingRepository.save(booking);
            bookingRepository.flush();
        });
    }
}
