package zti.kino.config;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Obsługa połączeń WebSocket dla aplikacji kina.
 * <p>
 * Utrzymuje listę aktywnych sesji klientów oraz umożliwia rozgłaszanie (broadcast)
 * wiadomości tekstowych do wszystkich podłączonych klientów jednocześnie — np. w celu
 * powiadomienia użytkowników w czasie rzeczywistym o zmianie dostępności miejsc na
 * seansie. Endpoint jest rejestrowany przez {@link WebSocketConfig}.
 *
 * @see WebSocketConfig
 */
@Component
public class CinemaWebSocketHandler extends TextWebSocketHandler {

    /**
     * Lista aktualnie aktywnych sesji WebSocket.
     * <p>
     * Wykorzystuje {@link CopyOnWriteArrayList}, ponieważ dostęp do listy odbywa się
     * współbieżnie z wielu wątków (nowe połączenia, rozłączenia i rozgłaszanie wiadomości
     * mogą zachodzić w tym samym czasie).
     */
    private final List<WebSocketSession> sessions = new CopyOnWriteArrayList<>();

    /**
     * Wywoływane automatycznie po nawiązaniu nowego połączenia WebSocket.
     * Dodaje nową sesję do listy aktywnych sesji, dzięki czemu klient zacznie
     * otrzymywać kolejne wiadomości rozgłaszane przez {@link #broadcast(String)}.
     *
     * @param session nowo nawiązana sesja WebSocket
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);
    }

    /**
     * Wywoływane automatycznie po zamknięciu połączenia WebSocket.
     * Usuwa sesję z listy aktywnych sesji, aby uniknąć prób wysyłania wiadomości
     * do nieaktywnego klienta.
     *
     * @param session sesja WebSocket, która została zamknięta
     * @param status  status zamknięcia połączenia
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, org.springframework.web.socket.CloseStatus status) {
        sessions.remove(session);
    }

    /**
     * Wysyła podaną wiadomość tekstową do wszystkich aktualnie otwartych sesji
     * WebSocket (rozgłoszenie do wszystkich podłączonych klientów).
     * <p>
     * Sesje, które nie są już otwarte, są pomijane. Błędy wysyłki dla pojedynczej
     * sesji (np. nagłe rozłączenie klienta) są jedynie logowane do konsoli i nie
     * przerywają wysyłki do pozostałych sesji.
     *
     * @param message treść wiadomości do rozgłoszenia, zwykle w formacie JSON
     */
    public void broadcast(String message) {
        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage(message));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
