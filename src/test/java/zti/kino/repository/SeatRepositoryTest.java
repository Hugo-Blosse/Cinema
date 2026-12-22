package zti.kino.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import zti.kino.model.Seat;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
class SeatRepositoryTest {

    @Autowired
    private SeatRepository seatRepository;

    @Test
    void save_shouldPersistSeatWithGeneratedId() {
        Seat seat = Seat.builder().rowNumber(3).seatNumber(7).build();

        Seat saved = seatRepository.save(seat);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getRowNumber()).isEqualTo(3);
        assertThat(saved.getSeatNumber()).isEqualTo(7);
    }

    @Test
    void findAllById_shouldReturnOnlyRequestedSeats() {
        Seat seat1 = seatRepository.save(Seat.builder().rowNumber(1).seatNumber(1).build());
        Seat seat2 = seatRepository.save(Seat.builder().rowNumber(1).seatNumber(2).build());
        seatRepository.save(Seat.builder().rowNumber(1).seatNumber(3).build());

        List<Seat> result = seatRepository.findAllById(List.of(seat1.getId(), seat2.getId()));

        assertThat(result).extracting(Seat::getId)
                .containsExactlyInAnyOrder(seat1.getId(), seat2.getId());
    }

    @Test
    void findAll_shouldReturnAllSeats() {
        seatRepository.save(Seat.builder().rowNumber(1).seatNumber(1).build());
        seatRepository.save(Seat.builder().rowNumber(2).seatNumber(1).build());

        List<Seat> result = seatRepository.findAll();

        assertThat(result).hasSize(2);
    }

    @Test
    void save_shouldEnforceNotNullRowNumber() {
        Seat seat = Seat.builder().seatNumber(1).build(); // brak rowNumber -> NOT NULL

        assertThrows(DataIntegrityViolationException.class, () -> {
            seatRepository.save(seat);
            seatRepository.flush();
        });
    }

    @Test
    void save_shouldEnforceNotNullSeatNumber() {
        Seat seat = Seat.builder().rowNumber(1).build(); // brak seatNumber -> NOT NULL

        assertThrows(DataIntegrityViolationException.class, () -> {
            seatRepository.save(seat);
            seatRepository.flush();
        });
    }
}
