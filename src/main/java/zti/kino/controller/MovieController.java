package zti.kino.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import zti.kino.model.Movie;
import zti.kino.repository.MovieRepository;
import java.util.List;

/**
 * Kontroler REST do zarządzania repertuarem kina (filmami).
 * <p>
 * Odczyt (lista filmów, szczegóły filmu) jest publiczny — niezalogowany użytkownik
 * może przeglądać repertuar. Dodawanie, edycja i usuwanie filmów jest zarezerwowane
 * dla administratora ({@code @PreAuthorize("hasRole('ADMIN')")}).
 */
@RestController
@RequestMapping("/api/movies")
public class MovieController {

    @Autowired
    private MovieRepository movieRepository;

    /**
     * Zwraca pełny repertuar — wszystkie filmy zapisane w systemie.
     *
     * @return lista wszystkich filmów
     */
    @GetMapping
    public List<Movie> getAllMovies() {
        return movieRepository.findAll();
    }

    /**
     * Zwraca szczegóły jednego filmu po ID.
     *
     * @param id ID filmu
     * @return znaleziony film
     * @throws RuntimeException jeśli film o podanym ID nie istnieje
     */
    @GetMapping("/{id}")
    public Movie getMovieById(@PathVariable Long id) {
        return movieRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Movie not found"));
    }

    /**
     * Dodaje nowy film do repertuaru.
     * <p>
     * Dostępne tylko dla administratora.
     *
     * @param movie dane nowego filmu
     * @return zapisany film (z wygenerowanym ID)
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Movie createMovie(@RequestBody Movie movie) {
        return movieRepository.save(movie);
    }

    /**
     * Aktualizuje dane istniejącego filmu (tytuł, opis, czas trwania, gatunek).
     * <p>
     * Dostępne tylko dla administratora.
     *
     * @param id           ID filmu do aktualizacji
     * @param movieDetails obiekt z nowymi wartościami pól
     * @return zaktualizowany film
     * @throws RuntimeException jeśli film o podanym ID nie istnieje
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Movie updateMovie(@PathVariable Long id, @RequestBody Movie movieDetails) {
        Movie movie = movieRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Movie not found"));

        movie.setTitle(movieDetails.getTitle());
        movie.setDescription(movieDetails.getDescription());
        movie.setDuration(movieDetails.getDuration());
        movie.setGenre(movieDetails.getGenre());

        return movieRepository.save(movie);
    }

    /**
     * Usuwa film z repertuaru.
     * <p>
     * Dostępne tylko dla administratora. Dzięki {@code cascade = CascadeType.ALL,
     * orphanRemoval = true} na {@code Movie.screenings} usunięcie filmu kaskadowo
     * usuwa też wszystkie powiązane z nim seanse (a przez to i ich rezerwacje).
     *
     * @param id ID filmu do usunięcia
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteMovie(@PathVariable Long id) {
        movieRepository.deleteById(id);
    }
}
