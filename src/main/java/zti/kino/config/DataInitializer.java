package zti.kino.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import zti.kino.model.*;
import zti.kino.repository.*;

import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * Seeduje przykładowe dane (administrator, użytkownik testowy, filmy, seanse, miejsca)
 * przy starcie aplikacji.
 * <p>
 * UWAGA: seedowanie jest wykonywane tylko wtedy, gdy tabela użytkowników jest pusta.
 * Bez tej kontroli każdy restart aplikacji na trwałej bazie danych (np. PostgreSQL
 * w kontenerze, w przeciwieństwie do efemerycznej H2 in-memory) próbowałby wstawić
 * te same dane ponownie i zakończyłby się błędem naruszenia unikalności
 * username/email (DataIntegrityViolationException), uniemożliwiając start aplikacji.
 */
@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    /** Koder haseł wykorzystywany do zahaszowania haseł przykładowych użytkowników. */
    private final PasswordEncoder passwordEncoder;

    /**
     * Tworzy {@link CommandLineRunner}, który jest automatycznie uruchamiany przez
     * Spring Boot tuż po starcie kontekstu aplikacji.
     * <p>
     * Runner sprawdza, czy w bazie danych istnieją już jacyś użytkownicy — jeśli tak,
     * inicjalizacja jest pomijana (patrz uwaga w dokumentacji klasy). W przeciwnym razie
     * tworzy i zapisuje w bazie:
     * <ul>
     *     <li>dwóch przykładowych użytkowników (administratora oraz zwykłego użytkownika),</li>
     *     <li>pięć przykładowych filmów wraz z opisami, czasem trwania i gatunkiem,</li>
     *     <li>sześć przykładowych seansów powiązanych z tymi filmami,</li>
     *     <li>siatkę 5x5 przykładowych miejsc na sali kinowej.</li>
     * </ul>
     *
     * @param userRepository      repozytorium do zapisu przykładowych użytkowników
     * @param movieRepository     repozytorium do zapisu przykładowych filmów
     * @param screeningRepository repozytorium do zapisu przykładowych seansów
     * @param seatRepository      repozytorium do zapisu przykładowych miejsc
     * @return {@link CommandLineRunner} wykonujący seedowanie danych przy starcie aplikacji
     */
    @Bean
    CommandLineRunner initData(
            UserRepository userRepository,
            MovieRepository movieRepository,
            ScreeningRepository screeningRepository,
            SeatRepository seatRepository) {
        return args -> {
            if (userRepository.count() > 0) {
                System.out.println("Dane przykładowe już istnieją — pomijam inicjalizację.");
                return;
            }

            // Add sample Users
            User admin = User.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin123"))
                    .email("admin@kino.pl")
                    .role(Role.ADMIN)
                    .build();

            User user = User.builder()
                    .username("jan")
                    .password(passwordEncoder.encode("haslo123"))
                    .email("jan@example.com")
                    .role(Role.USER)
                    .build();

            userRepository.saveAll(Arrays.asList(admin, user));

            // Add sample Movies
            Movie m1 = Movie.builder()
                    .title("Inception")
                    .description("A thief who steals corporate secrets through the use of dream-sharing technology.")
                    .duration(148)
                    .genre("Sci-Fi")
                    .build();

            Movie m2 = Movie.builder()
                    .title("Interstellar")
                    .description("A team of explorers travel through a wormhole in space in an attempt to ensure humanity's survival.")
                    .duration(169)
                    .genre("Sci-Fi")
                    .build();

            Movie m3 = Movie.builder()
                    .title("The Dark Knight")
                    .description("When the menace known as the Joker wreaks havoc and chaos on the people of Gotham.")
                    .duration(152)
                    .genre("Action")
                    .build();

            Movie m4 = Movie.builder()
                    .title("Pulp Fiction")
                    .description("The lives of two mob hitmen, a boxer, a gangster and his wife, and a pair of diner bandits intertwine.")
                    .duration(154)
                    .genre("Crime")
                    .build();

            Movie m5 = Movie.builder()
                    .title("The Matrix")
                    .description("A computer hacker learns from mysterious rebels about the true nature of his reality.")
                    .duration(136)
                    .genre("Sci-Fi")
                    .build();

            movieRepository.saveAll(Arrays.asList(m1, m2, m3, m4, m5));

            // Add sample Screenings
            Screening s1 = Screening.builder()
                    .movie(m1)
                    .startTime(LocalDateTime.now().plusDays(1).withHour(18).withMinute(0))
                    .price(25.0)
                    .build();

            Screening s2 = Screening.builder()
                    .movie(m1)
                    .startTime(LocalDateTime.now().plusDays(1).withHour(21).withMinute(0))
                    .price(25.0)
                    .build();

            Screening s3 = Screening.builder()
                    .movie(m2)
                    .startTime(LocalDateTime.now().plusDays(1).withHour(17).withMinute(0))
                    .price(28.0)
                    .build();

            Screening s4 = Screening.builder()
                    .movie(m3)
                    .startTime(LocalDateTime.now().plusDays(2).withHour(20).withMinute(30))
                    .price(22.0)
                    .build();

            Screening s5 = Screening.builder()
                    .movie(m4)
                    .startTime(LocalDateTime.now().plusDays(2).withHour(22).withMinute(0))
                    .price(20.0)
                    .build();

            Screening s6 = Screening.builder()
                    .movie(m5)
                    .startTime(LocalDateTime.now().plusDays(3).withHour(19).withMinute(0))
                    .price(24.0)
                    .build();

            screeningRepository.saveAll(Arrays.asList(s1, s2, s3, s4, s5, s6));

            // Add sample Seats (simple 5x5 grid)
            for (int r = 1; r <= 5; r++) {
                for (int s = 1; s <= 5; s++) {
                    seatRepository.save(Seat.builder().rowNumber(r).seatNumber(s).build());
                }
            }

            System.out.println("Sample data initialized!");
        };
    }
}
