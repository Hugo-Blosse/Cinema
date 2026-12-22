package zti.kino.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import zti.kino.model.Movie;
import zti.kino.model.Screening;
import zti.kino.repository.ScreeningRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Uwaga: pole `price` w Screening nie jest tu testowane bezpośrednio, bo jego konkretny typ
 * (BigDecimal / Double / Integer) nie jest znany z samego kontrolera. Pozostałe pola
 * (movie, startTime) pokrywają tę samą logikę kopiowania, więc test dla `price` można
 * dopisać analogicznie po sprawdzeniu typu w encji.
 */
@ExtendWith(MockitoExtension.class)
class ScreeningControllerTest {

    @Mock
    private ScreeningRepository screeningRepository;

    @InjectMocks
    private ScreeningController screeningController;

    private Screening screening;
    private Movie movie;

    @BeforeEach
    void setUp() {
        movie = Movie.builder().id(1L).title("Incepcja").build();
        screening = Screening.builder()
                .id(10L)
                .movie(movie)
                .startTime(LocalDateTime.of(2026, 7, 1, 18, 0))
                .build();
    }

    @Test
    void getAllScreenings_shouldReturnAllFromRepository() {
        when(screeningRepository.findAll()).thenReturn(List.of(screening));

        List<Screening> result = screeningController.getAllScreenings();

        assertThat(result).containsExactly(screening);
    }

    @Test
    void getScreeningsByMovie_shouldDelegateToRepository() {
        when(screeningRepository.findByMovieId(1L)).thenReturn(List.of(screening));

        List<Screening> result = screeningController.getScreeningsByMovie(1L);

        assertThat(result).containsExactly(screening);
        verify(screeningRepository).findByMovieId(1L);
    }

    @Test
    void getScreeningById_shouldReturnScreening_whenFound() {
        when(screeningRepository.findById(10L)).thenReturn(Optional.of(screening));

        Screening result = screeningController.getScreeningById(10L);

        assertThat(result).isEqualTo(screening);
    }

    @Test
    void getScreeningById_shouldThrow_whenNotFound() {
        when(screeningRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> screeningController.getScreeningById(404L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Screening not found");
    }

    @Test
    void createScreening_shouldSaveAndReturn() {
        when(screeningRepository.save(screening)).thenReturn(screening);

        Screening result = screeningController.createScreening(screening);

        assertThat(result).isEqualTo(screening);
        verify(screeningRepository).save(screening);
    }

    @Test
    void updateScreening_shouldUpdateFieldsAndSave_whenFound() {
        Movie newMovie = Movie.builder().id(2L).title("Interstellar").build();
        Screening updatedDetails = Screening.builder()
                .movie(newMovie)
                .startTime(LocalDateTime.of(2026, 8, 1, 20, 0))
                .build();

        when(screeningRepository.findById(10L)).thenReturn(Optional.of(screening));
        when(screeningRepository.save(any(Screening.class))).thenAnswer(inv -> inv.getArgument(0));

        Screening result = screeningController.updateScreening(10L, updatedDetails);

        assertThat(result.getMovie()).isEqualTo(newMovie);
        assertThat(result.getStartTime()).isEqualTo(LocalDateTime.of(2026, 8, 1, 20, 0));
        verify(screeningRepository).save(screening);
    }

    @Test
    void updateScreening_shouldThrow_whenNotFound() {
        when(screeningRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> screeningController.updateScreening(404L, screening))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Screening not found");

        verify(screeningRepository, never()).save(any());
    }

    @Test
    void deleteScreening_shouldCallRepositoryDeleteById() {
        screeningController.deleteScreening(10L);

        verify(screeningRepository).deleteById(10L);
    }
}
