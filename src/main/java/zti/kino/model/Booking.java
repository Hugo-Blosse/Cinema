package zti.kino.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Rezerwacja jednego lub więcej miejsc ({@link Seat}) na konkretny {@link Screening}
 * przez konkretnego {@link User}.
 * <p>
 * Relacja do miejsc jest wiele-do-wielu, realizowana przez tabelę łączącą
 * {@code booking_seats} — to samo miejsce może występować w wielu rezerwacjach
 * (na różnych seansach), ale logika kontrolera rezerwacji gwarantuje, że dla jednego
 * seansu dane miejsce trafia tylko do jednej aktywnej rezerwacji.
 * <p>
 * Pole {@link #status} jest zwykłym {@code String} (np. {@code "CONFIRMED"}), nie
 * enumem — wartości nie są walidowane na poziomie encji.
 */
@Entity
@Table(name = "bookings")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking {

    /** Unikalny identyfikator rezerwacji, generowany przez bazę danych. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Użytkownik, który dokonał rezerwacji. */
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Seans, na który zostały zarezerwowane miejsca. */
    @ManyToOne
    @JoinColumn(name = "screening_id", nullable = false)
    private Screening screening;

    /**
     * Miejsca objęte tą rezerwacją. Relacja wiele-do-wielu przez tabelę łączącą
     * {@code booking_seats}.
     */
    @ManyToMany
    @JoinTable(
            name = "booking_seats",
            joinColumns = @JoinColumn(name = "booking_id"),
            inverseJoinColumns = @JoinColumn(name = "seat_id")
    )
    private List<Seat> seats;

    /** Data i czas utworzenia rezerwacji. */
    @Column(nullable = false)
    private LocalDateTime bookingTime;

    /** Status rezerwacji (np. {@code "CONFIRMED"}, {@code "CANCELLED"}). */
    private String status;
}