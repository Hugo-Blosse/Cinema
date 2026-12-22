package zti.kino.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import zti.kino.model.Screening;
import zti.kino.repository.ScreeningRepository;
import java.util.List;

/**
 * Kontroler REST do zarządzania seansami.
 * <p>
 * Odczyt (lista seansów, seanse dla danego filmu, szczegóły seansu) jest publiczny —
 * niezalogowany użytkownik może przeglądać dostępne seanse przed rejestracją.
 * Dodawanie, edycja i usuwanie seansów jest zarezerwowane dla administratora
 * ({@code @PreAuthorize("hasRole('ADMIN')")}).
 */
@RestController
@RequestMapping("/api/screenings")
public class ScreeningController {

    @Autowired
    private ScreeningRepository screeningRepository;

    /**
     * Zwraca wszystkie seanse zapisane w systemie.
     *
     * @return lista wszystkich seansów
     */
    @GetMapping
    public List<Screening> getAllScreenings() {
        return screeningRepository.findAll();
    }

    /**
     * Zwraca wszystkie seanse danego filmu.
     *
     * @param movieId ID filmu
     * @return lista seansów dla podanego filmu (może być pusta)
     */
    @GetMapping("/movie/{movieId}")
    public List<Screening> getScreeningsByMovie(@PathVariable Long movieId) {
        return screeningRepository.findByMovieId(movieId);
    }

    /**
     * Zwraca szczegóły jednego seansu po ID.
     *
     * @param id ID seansu
     * @return znaleziony seans
     * @throws RuntimeException jeśli seans o podanym ID nie istnieje
     */
    @GetMapping("/{id}")
    public Screening getScreeningById(@PathVariable Long id) {
        return screeningRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Screening not found"));
    }

    /**
     * Dodaje nowy seans.
     * <p>
     * Dostępne tylko dla administratora.
     *
     * @param screening dane nowego seansu (film, czas startu, cena)
     * @return zapisany seans (z wygenerowanym ID)
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Screening createScreening(@RequestBody Screening screening) {
        return screeningRepository.save(screening);
    }

    /**
     * Aktualizuje dane istniejącego seansu (film, czas startu, cena).
     * <p>
     * Dostępne tylko dla administratora.
     *
     * @param id               ID seansu do aktualizacji
     * @param screeningDetails obiekt z nowymi wartościami pól
     * @return zaktualizowany seans
     * @throws RuntimeException jeśli seans o podanym ID nie istnieje
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Screening updateScreening(@PathVariable Long id, @RequestBody Screening screeningDetails) {
        Screening screening = screeningRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Screening not found"));

        screening.setMovie(screeningDetails.getMovie());
        screening.setStartTime(screeningDetails.getStartTime());
        screening.setPrice(screeningDetails.getPrice());

        return screeningRepository.save(screening);
    }

    /**
     * Usuwa seans.
     * <p>
     * Dostępne tylko dla administratora. Dzięki {@code cascade = CascadeType.ALL,
     * orphanRemoval = true} na {@code Screening.bookings} usunięcie seansu kaskadowo
     * usuwa też wszystkie powiązane z nim rezerwacje.
     *
     * @param id ID seansu do usunięcia
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteScreening(@PathVariable Long id) {
        screeningRepository.deleteById(id);
    }
}
