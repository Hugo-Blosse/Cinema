package zti.kino.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Seans — konkretny termin wyświetlania danego {@link Movie} w określonej cenie.
 * <p>
 * Powiązany z wieloma {@link Booking} (rezerwacjami) relacją jeden-do-wielu, z
 * {@code cascade = CascadeType.ALL, orphanRemoval = true} — usunięcie seansu kaskadowo
 * usuwa też wszystkie rezerwacje na ten seans, dzięki czemu kontroler zarządzający
 * seansami może bezpiecznie wywołać samo {@code deleteById}, bez ręcznego czyszczenia
 * powiązanych rezerwacji.
 * <p>
 * Pole {@link #bookings} jest oznaczone {@link JsonIgnore}, żeby uniknąć nieskończonej
 * rekurencji przy serializacji JSON (Screening → Booking → Screening → ...).
 */
@Entity
@Table(name = "screenings")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Screening {

    /** Unikalny identyfikator seansu, generowany przez bazę danych. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Film wyświetlany na tym seansie. */
    @ManyToOne
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    /** Data i godzina rozpoczęcia seansu. */
    @Column(nullable = false)
    private LocalDateTime startTime;

    /** Cena biletu na ten seans. */
    @Column(nullable = false)
    private Double price;

    /**
     * Wszystkie rezerwacje na ten seans. Strona odwrotna relacji (mapowana przez
     * {@code Booking.screening}) — usunięcie seansu kaskadowo usuwa też te rezerwacje.
     */
    @OneToMany(mappedBy = "screening", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    @ToString.Exclude
    private List<Booking> bookings;
}