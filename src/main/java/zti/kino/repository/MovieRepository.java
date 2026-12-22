package zti.kino.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import zti.kino.model.Movie;

/**
 * Dostęp do danych filmów.
 * <p>
 * Nie zawiera customowych metod zapytań — wszystkie operacje na repertuarze
 * korzystają wyłącznie ze standardowego CRUD dziedziczonego z {@link JpaRepository}
 * ({@code findAll}, {@code findById}, {@code save}, {@code deleteById}).
 */
@Repository
public interface MovieRepository extends JpaRepository<Movie, Long> {
}