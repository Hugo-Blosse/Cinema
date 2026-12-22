package zti.kino.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import zti.kino.model.Booking;
import java.util.List;

/**
 * Dostęp do danych rezerwacji.
 * <p>
 * Standardowe operacje CRUD pochodzą z {@link JpaRepository}. Dodatkowo wystawia
 * {@link #findByUserId(Long)}, wykorzystywane przez kontroler rezerwacji do zwracania
 * rezerwacji konkretnego użytkownika (podgląd własnych rezerwacji).
 */
@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * Zwraca wszystkie rezerwacje danego użytkownika.
     *
     * @param userId ID użytkownika
     * @return lista rezerwacji użytkownika (może być pusta)
     */
    List<Booking> findByUserId(Long userId);
}