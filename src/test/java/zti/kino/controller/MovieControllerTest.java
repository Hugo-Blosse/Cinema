package zti.kino.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import zti.kino.model.Movie;
import zti.kino.repository.MovieRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Testy zakładają, że {@code Movie} ma Lombok @Builder/@Data (analogicznie do User i Booking
 * w istniejącym kodzie). Jeśli Movie nie ma buildera, zamień Movie.builder()...build()
 * na konstruktor / settery.
 */
@ExtendWith(MockitoExtension.class)
class MovieControllerTest {

    @Mock
    private MovieRepository movieRepository;

    @InjectMocks
    private MovieController movieController;

    private Movie movie;

    @BeforeEach
    void setUp() {
        movie = Movie.builder()
                .id(1L)
                .title("Incepcja")
                .description("Thriller o snach")
                .duration(148)
                .genre("Sci-Fi")
                .build();
    }

    @Test
    void getAllMovies_shouldReturnAllMoviesFromRepository() {
        when(movieRepository.findAll()).thenReturn(List.of(movie));

        List<Movie> result = movieController.getAllMovies();

        assertThat(result).hasSize(1).containsExactly(movie);
        verify(movieRepository).findAll();
    }

    @Test
    void getAllMovies_shouldReturnEmptyList_whenNoMoviesExist() {
        when(movieRepository.findAll()).thenReturn(List.of());

        List<Movie> result = movieController.getAllMovies();

        assertThat(result).isEmpty();
    }

    @Test
    void getMovieById_shouldReturnMovie_whenFound() {
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));

        Movie result = movieController.getMovieById(1L);

        assertThat(result).isEqualTo(movie);
    }

    @Test
    void getMovieById_shouldThrow_whenNotFound() {
        when(movieRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> movieController.getMovieById(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Movie not found");
    }

    @Test
    void createMovie_shouldSaveAndReturnMovie() {
        when(movieRepository.save(movie)).thenReturn(movie);

        Movie result = movieController.createMovie(movie);

        assertThat(result).isEqualTo(movie);
        verify(movieRepository).save(movie);
    }

    @Test
    void updateMovie_shouldUpdateFieldsAndSave_whenFound() {
        Movie updatedDetails = Movie.builder()
                .title("Incepcja (Director's Cut)")
                .description("Zaktualizowany opis")
                .duration(160)
                .genre("Thriller")
                .build();

        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(movieRepository.save(any(Movie.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Movie result = movieController.updateMovie(1L, updatedDetails);

        assertThat(result.getTitle()).isEqualTo("Incepcja (Director's Cut)");
        assertThat(result.getDescription()).isEqualTo("Zaktualizowany opis");
        assertThat(result.getDuration()).isEqualTo(160);
        assertThat(result.getGenre()).isEqualTo("Thriller");
        // updateMovie modyfikuje encję znalezioną w repozytorium, nie `updatedDetails`
        verify(movieRepository).save(movie);
    }

    @Test
    void updateMovie_shouldThrow_whenNotFound() {
        when(movieRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> movieController.updateMovie(99L, movie))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Movie not found");

        verify(movieRepository, never()).save(any());
    }

    @Test
    void deleteMovie_shouldCallRepositoryDeleteById() {
        movieController.deleteMovie(1L);

        verify(movieRepository).deleteById(1L);
    }
}
