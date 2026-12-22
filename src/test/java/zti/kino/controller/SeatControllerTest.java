package zti.kino.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import zti.kino.model.Seat;
import zti.kino.repository.SeatRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SeatControllerTest {

    @Mock
    private SeatRepository seatRepository;

    @InjectMocks
    private SeatController seatController;

    @Test
    void getAllSeats_shouldReturnAllSeatsFromRepository() {
        Seat seat1 = Seat.builder().id(1L).build();
        Seat seat2 = Seat.builder().id(2L).build();
        when(seatRepository.findAll()).thenReturn(List.of(seat1, seat2));

        List<Seat> result = seatController.getAllSeats();

        assertThat(result).containsExactly(seat1, seat2);
        verify(seatRepository).findAll();
    }

    @Test
    void getAllSeats_shouldReturnEmptyList_whenNoSeatsExist() {
        when(seatRepository.findAll()).thenReturn(List.of());

        List<Seat> result = seatController.getAllSeats();

        assertThat(result).isEmpty();
    }
}
