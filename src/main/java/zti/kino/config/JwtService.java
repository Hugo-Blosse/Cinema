package zti.kino.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Serwis odpowiedzialny za generowanie i walidację tokenów JWT (JSON Web Token)
 * wykorzystywanych do bezstanowego uwierzytelniania w aplikacji.
 * <p>
 * Tokeny są podpisywane algorytmem HMAC-SHA przy użyciu sekretu skonfigurowanego
 * w {@link #secretKey}. Wygenerowany token zawiera nazwę użytkownika jako "subject"
 * oraz datę wydania i wygaśnięcia (domyślnie ważny przez 24 godziny).
 *
 * @see JwtAuthenticationFilter
 */
@Service
public class JwtService {

    /**
     * Sekret podpisujący tokeny JWT — wstrzykiwany z konfiguracji (application.properties
     * lub zmienna środowiskowa), a nie zahardkodowany w kodzie źródłowym. Dodaj do
     * application.properties:
     * <pre>jwt.secret=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970</pre>
     * (to ta sama wartość, która była wcześniej zahardkodowana — zachowuje to ważność już
     * wydanych tokenów). W środowisku produkcyjnym nadpisz ją zmienną środowiskową, np.
     * {@code jwt.secret=${JWT_SECRET}}, i nie commituj realnego sekretu do repozytorium.
     */
    @Value("${jwt.secret}")
    private String secretKey;

    /**
     * Wyodrębnia nazwę użytkownika (claim "subject") z podanego tokenu JWT.
     *
     * @param token token JWT do analizy
     * @return nazwa użytkownika zapisana w tokenie
     * @throws io.jsonwebtoken.JwtException jeśli token jest nieprawidłowy, uszkodzony
     *                                       lub jego podpis nie może zostać zweryfikowany
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Wyodrębnia dowolny pojedynczy "claim" (atrybut) z tokenu JWT przy pomocy
     * podanej funkcji odczytującej.
     *
     * @param token          token JWT do analizy
     * @param claimsResolver funkcja wybierająca konkretny atrybut z obiektu {@link Claims}
     * @param <T>            typ zwracanej wartości atrybutu
     * @return wartość wybranego atrybutu
     * @throws io.jsonwebtoken.JwtException jeśli token jest nieprawidłowy, uszkodzony
     *                                       lub jego podpis nie może zostać zweryfikowany
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Generuje nowy token JWT dla podanego użytkownika, bez dodatkowych
     * niestandardowych atrybutów (claims).
     *
     * @param userDetails dane użytkownika, dla którego generowany jest token
     * @return podpisany token JWT w postaci ciągu znaków
     */
    public String generateToken(UserDetails userDetails) {
        return generateToken(new HashMap<>(), userDetails);
    }

    /**
     * Generuje nowy token JWT dla podanego użytkownika wraz z dodatkowymi,
     * niestandardowymi atrybutami (claims).
     * <p>
     * Token jest podpisywany kluczem zwróconym przez {@link #getSignInKey()},
     * a jego data wygaśnięcia ustawiana jest na 24 godziny od momentu wygenerowania.
     *
     * @param extraClaims dodatkowe atrybuty do umieszczenia w payloadzie tokenu
     * @param userDetails dane użytkownika, dla którego generowany jest token
     * @return podpisany token JWT w postaci ciągu znaków
     */
    public String generateToken(Map<String, Object> extraClaims, UserDetails userDetails) {
        return Jwts
                .builder()
                .claims(extraClaims)
                .subject(userDetails.getUsername())
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60 * 24))
                .signWith(getSignInKey())
                .compact();
    }

    /**
     * Sprawdza, czy podany token JWT jest ważny dla danego użytkownika.
     * <p>
     * Token jest uznawany za prawidłowy, jeśli nazwa użytkownika zapisana w tokenie
     * zgadza się z nazwą użytkownika z {@code userDetails} oraz token nie wygasł.
     *
     * @param token       token JWT do zweryfikowania
     * @param userDetails dane użytkownika, względem których weryfikowany jest token
     * @return {@code true} jeśli token jest ważny i należy do podanego użytkownika,
     *         w przeciwnym razie {@code false}
     * @throws io.jsonwebtoken.JwtException jeśli token jest nieprawidłowy, uszkodzony
     *                                       lub jego podpis nie może zostać zweryfikowany
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername())) && !isTokenExpired(token);
    }

    /**
     * Sprawdza, czy token JWT już wygasł, porównując jego datę wygaśnięcia
     * z aktualnym czasem systemowym.
     *
     * @param token token JWT do sprawdzenia
     * @return {@code true} jeśli token wygasł, w przeciwnym razie {@code false}
     */
    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /**
     * Wyodrębnia datę wygaśnięcia z podanego tokenu JWT.
     *
     * @param token token JWT do analizy
     * @return data wygaśnięcia tokenu
     */
    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Parsuje token JWT, weryfikuje jego podpis kluczem zwróconym przez
     * {@link #getSignInKey()} i zwraca zawarte w nim atrybuty (claims).
     *
     * @param token token JWT do sparsowania
     * @return obiekt {@link Claims} zawierający wszystkie atrybuty tokenu
     * @throws io.jsonwebtoken.JwtException jeśli token jest nieprawidłowy, uszkodzony
     *                                       lub jego podpis nie może zostać zweryfikowany
     */
    private Claims extractAllClaims(String token) {
        return Jwts
                .parser()
                .verifyWith(getSignInKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Dekoduje skonfigurowany sekret (zakodowany w Base64) i tworzy z niego
     * klucz HMAC-SHA wykorzystywany do podpisywania i weryfikacji tokenów JWT.
     *
     * @return klucz {@link SecretKey} używany do podpisu i weryfikacji tokenów
     */
    private SecretKey getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
