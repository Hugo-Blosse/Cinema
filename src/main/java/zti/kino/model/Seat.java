package zti.kino.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Fizyczne miejsce w sali kinowej, identyfikowane przez numer rzędu i numer miejsca
 * w rzędzie.
 * <p>
 * Miejsca są statyczne i niezależne od konkretnego seansu — ten sam {@code Seat}
 * może być powiązany z wieloma {@link Booking} (przez relację wiele-do-wielu
 * {@code Booking.seats}), ale dla danego seansu może być zarezerwowany tylko raz
 * — tę walidację wykonuje logika kontrolera rezerwacji, nie sama encja.
 */
@Entity
@Table(name = "seats")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Seat {

    /** Unikalny identyfikator miejsca, generowany przez bazę danych. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Numer rzędu w sali. */
    @Column(nullable = false)
    private Integer rowNumber;

    /** Numer miejsca w rzędzie. */
    @Column(nullable = false)
    private Integer seatNumber;
}