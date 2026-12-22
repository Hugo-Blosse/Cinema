package zti.kino.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.util.List;

/**
 * Film w repertuarze kina.
 * <p>
 * Powiązany z wieloma {@link Screening} (seansami) relacją jeden-do-wielu. Relacja ma
 * {@code cascade = CascadeType.ALL, orphanRemoval = true}, więc usunięcie filmu
 * kaskadowo usuwa też wszystkie jego seanse (a przez to, dzięki analogicznej kaskadzie
 * na {@link Screening#bookings}, również rezerwacje na te seanse).
 * <p>
 * Pole {@link #screenings} jest oznaczone {@link JsonIgnore}, żeby uniknąć nieskończonej
 * rekurencji przy serializacji JSON (Movie → Screening → Movie → ...).
 */
@Entity
@Table(name = "movies")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Movie {

    /** Unikalny identyfikator filmu, generowany przez bazę danych. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Tytuł filmu. */
    @Column(nullable = false)
    private String title;

    /** Opis/fabuła filmu (do 1000 znaków). */
    @Column(length = 1000)
    private String description;

    /** Czas trwania filmu w minutach. */
    private Integer duration;

    /** Gatunek filmu (np. "Sci-Fi", "Action"). */
    private String genre;

    /**
     * Wszystkie seanse tego filmu. Strona odwrotna relacji (mapowana przez
     * {@code Screening.movie}) — usunięcie filmu kaskadowo usuwa też te seanse.
     */
    @OneToMany(mappedBy = "movie", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    @ToString.Exclude
    private List<Screening> screenings;
}