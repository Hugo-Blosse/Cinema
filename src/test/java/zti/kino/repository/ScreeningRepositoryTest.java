package zti.kino.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import zti.kino.model.Booking;
import zti.kino.model.Movie;
import zti.kino.model.Role;
import zti.kino.model.Screening;
import zti.kino.model.User;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
class ScreeningRepositoryTest {

    @Autowired
    private ScreeningRepository screeningRepository;

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Movie movie1;
    private Movie movie2;

    @BeforeEach
    void setUp() {
        movie1 = movieRepository.save(Movie.builder().title("Incepcja").build());
        movie2 = movieRepository.save(Movie.builder().title("Interstellar").build());
    }

    @Test
    void findByMovieId_shouldReturnOnlyScreeningsForThatMovie() {
        Screening s1 = screeningRepository.save(Screening.builder()
                .movie(movie1).startTime(LocalDateTime.now().plusHours(1)).price(20.0).build());
        Screening s2 = screeningRepository.save(Screening.builder()
                .movie(movie1).startTime(LocalDateTime.now().plusHours(3)).price(25.0).build());
        screeningRepository.save(Screening.builder()
                .movie(movie2).startTime(LocalDateTime.now().plusHours(2)).price(22.0).build());

        List<Screening> result = screeningRepository.findByMovieId(movie1.getId());

        assertThat(result).extracting(Screening::getId)
                .containsExactlyInAnyOrder(s1.getId(), s2.getId());
    }

    @Test
    void findByMovieId_shouldReturnEmptyList_whenMovieHasNoScreenings() {
        List<Screening> result = screeningRepository.findByMovieId(movie2.getId());

        assertThat(result).isEmpty();
    }

    @Test
    void findByMovieId_shouldReturnEmptyList_whenMovieIdDoesNotExist() {
        List<Screening> result = screeningRepository.findByMovieId(9999L);

        assertThat(result).isEmpty();
    }

    @Test
    void save_shouldEnforceNotNullMovie() {
        Screening screening = Screening.builder()
                .startTime(LocalDateTime.now())
                .price(20.0)
                .build(); // brak movie -> kolumna movie_id jest NOT NULL

        assertThrows(DataIntegrityViolationException.class, () -> {
            screeningRepository.save(screening);
            screeningRepository.flush();
        });
    }

    @Test
    void deletingScreening_shouldCascadeDeleteItsBookings() {
        // To odtwarza realny scenariusz z ScreeningController.deleteScreening(), który woła
        // samo screeningRepository.deleteById(id) bez ręcznego usuwania rezerwacji. Bez
        // poprawnego cascade=ALL na Screening.bookings ta operacja wywaliłaby się
        // na naruszeniu klucza obcego (Booking.screening jest NOT NULL).
        User user = User.builder()
                .username("john").password("pw").email("john@example.com").role(Role.USER).build();
        entityManager.persist(user);

        Screening screening = Screening.builder()
                .movie(movie1).startTime(LocalDateTime.now().plusHours(1)).price(20.0).build();
        entityManager.persist(screening);

        Booking booking = Booking.builder()
                .user(user).screening(screening)
                .bookingTime(LocalDateTime.now()).status("CONFIRMED").build();
        entityManager.persist(booking);

        entityManager.flush();
        entityManager.clear();

        Screening reloadedScreening = screeningRepository.findById(screening.getId()).orElseThrow();
        screeningRepository.delete(reloadedScreening);
        screeningRepository.flush();

        assertThat(entityManager.find(Booking.class, booking.getId())).isNull();
    }
}
