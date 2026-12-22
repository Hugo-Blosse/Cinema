package zti.kino.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import zti.kino.model.Screening;
import java.util.List;

/**
 * Dostęp do danych seansów.
 * <p>
 * Standardowe operacje CRUD pochodzą z {@link JpaRepository}. Dodatkowo wystawia
 * {@link #findByMovieId(Long)}, wykorzystywane przez kontroler seansów do zwracania
 * seansów dla konkretnego filmu.
 */
@Repository
public interface ScreeningRepository extends JpaRepository<Screening, Long> {

    /**
     * Zwraca wszystkie seanse danego filmu.
     *
     * @param movieId ID filmu
     * @return lista seansów dla podanego filmu (może być pusta)
     */
    List<Screening> findByMovieId(Long movieId);
}