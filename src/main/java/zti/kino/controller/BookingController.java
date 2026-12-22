package zti.kino.controller;

import org.springframework.beans.factory.annotation.Autowired;
import zti.kino.config.CinemaWebSocketHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import zti.kino.model.*;
import zti.kino.repository.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Kontroler REST do zarządzania rezerwacjami miejsc na seanse.
 * <p>
 * Tworzenie, przeglądanie i edycja własnych rezerwacji wymaga zalogowania — użytkownik
 * może operować tylko na swoich rezerwacjach, administrator (rola {@link Role#ADMIN})
 * ma dostęp do wszystkich. Endpoint zwracający zarezerwowane miejsca na dany seans jest
 * publiczny (patrz {@code SecurityConfig}), żeby niezalogowany użytkownik mógł zobaczyć
 * dostępność miejsc przed rejestracją.
 * <p>
 * Po każdej operacji zmieniającej stan rezerwacji (tworzenie, edycja, usunięcie)
 * kontroler wysyła powiadomienie przez WebSocket ({@link CinemaWebSocketHandler}),
 * żeby inni klienci podglądający ten seans mogli odświeżyć układ zajętych miejsc
 * w czasie rzeczywistym.
 */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ScreeningRepository screeningRepository;
    @Autowired
    private SeatRepository seatRepository;
    @Autowired
    private CinemaWebSocketHandler webSocketHandler;

    /**
     * Tworzy nową rezerwację miejsc na wybrany seans dla zalogowanego użytkownika.
     * <p>
     * Użytkownik może rezerwować tylko dla samego siebie — {@code userId} musi zgadzać
     * się z ID aktualnie zalogowanego użytkownika. Przed zapisem sprawdzane jest, czy
     * żadne z wybranych miejsc nie jest już zarezerwowane na ten seans.
     *
     * @param userId         ID użytkownika, dla którego tworzona jest rezerwacja (musi być
     *                       zgodne z zalogowanym użytkownikiem)
     * @param screeningId    ID seansu, na który robiona jest rezerwacja
     * @param seatIds        lista ID wybranych miejsc
     * @param authentication kontekst bieżącego uwierzytelnionego użytkownika
     * @return zapisana rezerwacja ze statusem {@code CONFIRMED}
     * @throws RuntimeException jeśli {@code userId} nie zgadza się z zalogowanym
     *                          użytkownikiem, albo jeśli którekolwiek z wybranych
     *                          miejsc jest już zarezerwowane na ten seans
     */
    @PostMapping
    public Booking createBooking(@RequestParam Long userId, @RequestParam Long screeningId, @RequestBody List<Long> seatIds, Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        if (!currentUser.getId().equals(userId)) {
            throw new RuntimeException("You can only book for yourself");
        }

        User user = userRepository.findById(userId).orElseThrow();
        Screening screening = screeningRepository.findById(screeningId).orElseThrow();
        List<Seat> seats = seatRepository.findAllById(seatIds);

        // Validation: Check if any of the seats are already booked for this screening
        List<Long> alreadyBookedIds = getBookedSeatIds(screeningId);
        for (Long seatId : seatIds) {
            if (alreadyBookedIds.contains(seatId)) {
                throw new RuntimeException("One or more selected seats are already booked");
            }
        }

        Booking booking = Booking.builder()
                .user(user)
                .screening(screening)
                .seats(seats)
                .bookingTime(LocalDateTime.now())
                .status("CONFIRMED")
                .build();

        Booking savedBooking = bookingRepository.save(booking);

        // Notify clients about update (sending the screeningId that was updated)
        webSocketHandler.broadcast("UPDATE_SEATS:" + screeningId);

        return savedBooking;
    }

    /**
     * Zwraca jedną rezerwację po ID.
     * <p>
     * Dostępne tylko dla właściciela rezerwacji lub administratora.
     *
     * @param id             ID rezerwacji
     * @param authentication kontekst bieżącego uwierzytelnionego użytkownika
     * @return znaleziona rezerwacja
     * @throws RuntimeException jeśli rezerwacja nie istnieje, albo jeśli zalogowany
     *                          użytkownik nie jest jej właścicielem ani administratorem
     */
    @GetMapping("/{id}")
    public Booking getBookingById(@PathVariable Long id, Authentication authentication) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        User currentUser = (User) authentication.getPrincipal();
        if (!currentUser.getId().equals(booking.getUser().getId()) && currentUser.getRole() != Role.ADMIN) {
            throw new RuntimeException("Access denied");
        }

        return booking;
    }

    /**
     * Zwraca wszystkie rezerwacje danego użytkownika.
     * <p>
     * Dostępne tylko dla samego użytkownika lub administratora.
     *
     * @param userId         ID użytkownika, którego rezerwacje mają zostać zwrócone
     * @param authentication kontekst bieżącego uwierzytelnionego użytkownika
     * @return lista rezerwacji danego użytkownika (może być pusta)
     * @throws RuntimeException jeśli zalogowany użytkownik nie jest właścicielem
     *                          {@code userId} ani administratorem
     */
    @GetMapping("/user/{userId}")
    public List<Booking> getUserBookings(@PathVariable Long userId, Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        if (!currentUser.getId().equals(userId) && currentUser.getRole() != Role.ADMIN) {
            throw new RuntimeException("Access denied");
        }
        return bookingRepository.findByUserId(userId);
    }

    /**
     * Zwraca wszystkie rezerwacje w systemie.
     * <p>
     * Dostępne tylko dla administratora ({@code @PreAuthorize("hasRole('ADMIN')")}).
     *
     * @return lista wszystkich rezerwacji
     */
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    /**
     * Aktualizuje status istniejącej rezerwacji (np. na anulowaną).
     * <p>
     * Dostępne tylko dla właściciela rezerwacji lub administratora. Po zapisie
     * wysyłane jest powiadomienie WebSocket o zmianie dostępności miejsc na danym seansie.
     *
     * @param id             ID rezerwacji do aktualizacji
     * @param bookingDetails obiekt z nowym statusem (wykorzystywane jest tylko pole
     *                       {@code status})
     * @param authentication kontekst bieżącego uwierzytelnionego użytkownika
     * @return zaktualizowana rezerwacja
     * @throws RuntimeException jeśli rezerwacja nie istnieje, albo jeśli zalogowany
     *                          użytkownik nie jest jej właścicielem ani administratorem
     */
    @PutMapping("/{id}")
    public Booking updateBooking(@PathVariable Long id, @RequestBody Booking bookingDetails, Authentication authentication) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        User currentUser = (User) authentication.getPrincipal();
        if (!currentUser.getId().equals(booking.getUser().getId()) && currentUser.getRole() != Role.ADMIN) {
            throw new RuntimeException("Access denied");
        }

        booking.setStatus(bookingDetails.getStatus());
        Booking savedBooking = bookingRepository.save(booking);

        webSocketHandler.broadcast("UPDATE_SEATS:" + booking.getScreening().getId());

        return savedBooking;
    }

    /**
     * Usuwa rezerwację (anulowanie).
     * <p>
     * Dostępne tylko dla właściciela rezerwacji lub administratora. Jeśli rezerwacja
     * o podanym ID nie istnieje, metoda nic nie robi (brak błędu). Po usunięciu
     * wysyłane jest powiadomienie WebSocket o zwolnieniu miejsc na danym seansie.
     *
     * @param id             ID rezerwacji do usunięcia
     * @param authentication kontekst bieżącego uwierzytelnionego użytkownika
     * @throws RuntimeException jeśli zalogowany użytkownik nie jest właścicielem
     *                          istniejącej rezerwacji ani administratorem
     */
    @DeleteMapping("/{id}")
    public void deleteBooking(@PathVariable Long id, Authentication authentication) {
        Booking booking = bookingRepository.findById(id).orElse(null);
        if (booking != null) {
            User currentUser = (User) authentication.getPrincipal();
            if (!currentUser.getId().equals(booking.getUser().getId()) && currentUser.getRole() != Role.ADMIN) {
                throw new RuntimeException("Access denied");
            }

            Long screeningId = booking.getScreening().getId();
            bookingRepository.deleteById(id);
            webSocketHandler.broadcast("UPDATE_SEATS:" + screeningId);
        }
    }

    /**
     * Zwraca ID wszystkich miejsc zarezerwowanych na dany seans (niezależnie od tego,
     * który użytkownik je zarezerwował).
     * <p>
     * Endpoint publiczny — pozwala niezalogowanym użytkownikom zobaczyć dostępność
     * miejsc przed rejestracją/rezerwacją.
     *
     * @param screeningId ID seansu
     * @return lista ID zajętych miejsc (może być pusta)
     */
    @GetMapping("/screening/{screeningId}/booked-seats")
    public List<Long> getBookedSeatIds(@PathVariable Long screeningId) {
        List<Booking> bookings = bookingRepository.findAll().stream()
                .filter(b -> b.getScreening().getId().equals(screeningId))
                .collect(Collectors.toList());

        return bookings.stream()
                .flatMap(b -> b.getSeats().stream())
                .map(Seat::getId)
                .collect(Collectors.toList());
    }
}
