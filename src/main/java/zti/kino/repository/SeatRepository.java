package zti.kino.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import zti.kino.model.Seat;

/**
 * Dostęp do danych miejsc w sali kinowej.
 * <p>
 * Nie zawiera customowych metod zapytań — kontroler miejsc korzysta wyłącznie
 * ze standardowego CRUD dziedziczonego z {@link JpaRepository} ({@code findAll}),
 * a kontroler rezerwacji dodatkowo z {@code findAllById} przy tworzeniu rezerwacji.
 */
@Repository
public interface SeatRepository extends JpaRepository<Seat, Long> {
}