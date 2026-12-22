package zti.kino.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zti.kino.model.Seat;
import zti.kino.repository.SeatRepository;
import java.util.List;

/**
 * Kontroler REST do odczytu fizycznego układu miejsc w sali kinowej.
 * <p>
 * Miejsca ({@link Seat}) są statyczne i niezależne od seansu — reprezentują
 * fizyczne miejsca w sali (rząd + numer miejsca). Informacja o tym, które
 * konkretne miejsca są zajęte na dany seans, pochodzi z odpowiedniego endpointu
 * w {@code BookingController}, nie z tego kontrolera.
 * <p>
 * Endpoint jest publiczny — nie wymaga zalogowania.
 */
@RestController
@RequestMapping("/api/seats")
public class SeatController {

    @Autowired
    private SeatRepository seatRepository;

    /**
     * Zwraca wszystkie miejsca zdefiniowane w sali kinowej.
     *
     * @return lista wszystkich miejsc
     */
    @GetMapping
    public List<Seat> getAllSeats() {
        return seatRepository.findAll();
    }
}
