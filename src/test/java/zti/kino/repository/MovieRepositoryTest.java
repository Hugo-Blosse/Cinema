package zti.kino.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import zti.kino.model.Movie;
import zti.kino.model.Screening;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class MovieRepositoryTest {

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private ScreeningRepository screeningRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void save_shouldPersistMovieWithGeneratedId() {
        Movie movie = Movie.builder()
                .title("Incepcja")
                .description("Thriller o snach")
                .duration(148)
                .genre("Sci-Fi")
                .build();

        Movie saved = movieRepository.save(movie);

        assertThat(saved.getId()).isNotNull();
    }

    @Test
    void findById_shouldReturnMovie_whenExists() {
        Movie movie = movieRepository.save(Movie.builder().title("Dunkierka").build());

        Optional<Movie> result = movieRepository.findById(movie.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getTitle()).isEqualTo("Dunkierka");
    }

    @Test
    void findById_shouldReturnEmpty_whenMovieDoesNotExist() {
        Optional<Movie> result = movieRepository.findById(9999L);

        assertThat(result).isEmpty();
    }

    @Test
    void findAll_shouldReturnAllMovies() {
        movieRepository.save(Movie.builder().title("Film 1").build());
        movieRepository.save(Movie.builder().title("Film 2").build());

        List<Movie> result = movieRepository.findAll();

        assertThat(result).hasSize(2);
    }

    @Test
    void deleteById_shouldRemoveMovie_whenItHasNoScreenings() {
        Movie movie = movieRepository.save(Movie.builder().title("Do usunięcia").build());

        movieRepository.deleteById(movie.getId());

        assertThat(movieRepository.findById(movie.getId())).isEmpty();
    }

    @Test
    void deletingMovie_shouldCascadeDeleteItsScreenings() {
        // Zapisujemy przez EntityManager i robimy flush+clear, żeby kolejne wczytanie Movie
        // odbyło się "na świeżo" z bazy — to realnie testuje cascade=ALL na poziomie SQL,
        // a nie tylko zachowanie obiektu, który mieliśmy już w pamięci sesji.
        Movie movie = Movie.builder().title("Incepcja").build();
        entityManager.persist(movie);

        Screening screening = Screening.builder()
                .movie(movie)
                .startTime(LocalDateTime.now().plusDays(1))
                .price(25.0)
                .build();
        entityManager.persist(screening);
        entityManager.flush();
        entityManager.clear();

        Movie reloadedMovie = movieRepository.findById(movie.getId()).orElseThrow();
        movieRepository.delete(reloadedMovie);
        movieRepository.flush();

        assertThat(screeningRepository.findById(screening.getId())).isEmpty();
    }
}
