package zti.kino.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Konfiguracja obsługi połączeń WebSocket w aplikacji.
 * <p>
 * Rejestruje {@link CinemaWebSocketHandler} pod ścieżką {@code /cinema-websocket},
 * umożliwiając klientom (np. frontendowi) nawiązanie połączenia w czasie rzeczywistym
 * w celu otrzymywania powiadomień rozgłaszanych przez serwer (np. o zmianie
 * dostępności miejsc). Endpoint ten jest jednocześnie zwolniony z wymogu
 * uwierzytelnienia w {@link SecurityConfig}.
 *
 * @see CinemaWebSocketHandler
 * @see SecurityConfig
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    /** Handler obsługujący wiadomości i sesje WebSocket dla aplikacji kina. */
    @Autowired
    private CinemaWebSocketHandler cinemaWebSocketHandler;

    /**
     * Rejestruje handler WebSocket pod ścieżką {@code /cinema-websocket}.
     * <p>
     * Dozwolone są połączenia z dowolnego pochodzenia ({@code setAllowedOriginPatterns("*")}),
     * co upraszcza integrację z frontendem podczas developmentu, ale w środowisku
     * produkcyjnym warto rozważyć ograniczenie tej listy do zaufanych domen.
     *
     * @param registry rejestr handlerów WebSocket dostarczany przez Spring
     */
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(cinemaWebSocketHandler, "/cinema-websocket")
                .setAllowedOriginPatterns("*");
    }
}
