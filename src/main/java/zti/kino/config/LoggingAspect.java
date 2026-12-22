package zti.kino.config;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Aspekt AOP odpowiedzialny za automatyczne logowanie wejść i wyjść z metod
 * kontrolerów REST.
 * <p>
 * Przechwytuje wywołania wszystkich metod w pakiecie {@code zti.kino.controller}
 * i jego podpakietach (zobacz {@link #controllerMethods()}), logując nazwę metody
 * oraz — odpowiednio — przekazane argumenty przed jej wykonaniem i zwróconą wartość
 * po jej zakończeniu. Ułatwia to debugowanie i monitorowanie ruchu przechodzącego
 * przez warstwę kontrolerów bez konieczności ręcznego dodawania logów w każdej metodzie.
 */
@Aspect
@Component
public class LoggingAspect {

    /** Logger używany do zapisu informacji o wejściach i wyjściach z metod kontrolerów. */
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    /**
     * Punkt przecięcia (pointcut) obejmujący wszystkie metody klas znajdujących się
     * w pakiecie {@code zti.kino.controller} oraz jego podpakietach.
     */
    @Pointcut("within(zti.kino.controller..*)")
    public void controllerMethods() {}

    /**
     * Logowanie wykonywane przed wywołaniem dowolnej metody kontrolera objętej
     * punktem przecięcia {@link #controllerMethods()}.
     * <p>
     * Argumenty metody są formatowane do postaci czytelnej dla logów: proste typy
     * ({@link String}, {@link Number}, {@link Boolean}) są wypisywane wprost,
     * obiekt {@link org.springframework.security.core.Authentication} jest
     * skracany do nazwy zalogowanego użytkownika, a pozostałe, bardziej złożone
     * obiekty są reprezentowane jako nazwa klasy wraz z identyfikatorem
     * tożsamości (hash), aby uniknąć przypadkowego zalogowania wrażliwych danych
     * (np. pełnego obiektu encji).
     *
     * @param joinPoint punkt przecięcia reprezentujący przechwycone wywołanie metody
     */
    @Before("controllerMethods()")
    public void logBefore(JoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        String argsString = Arrays.stream(args)
                .map(arg -> {
                    if (arg == null) return "null";
                    if (arg instanceof String || arg instanceof Number || arg instanceof Boolean) {
                        return arg.toString();
                    }
                    if (arg instanceof org.springframework.security.core.Authentication auth) {
                        return "Auth(" + auth.getName() + ")";
                    }
                    return arg.getClass().getSimpleName() + "@" + Integer.toHexString(System.identityHashCode(arg));
                })
                .collect(Collectors.joining(", "));

        logger.info("Entering method: {} with arguments: [{}]", 
                joinPoint.getSignature().toShortString(), 
                argsString);
    }

    /**
     * Logowanie wykonywane po pomyślnym zwróceniu wartości przez dowolną metodę
     * kontrolera objętą punktem przecięcia {@link #controllerMethods()}.
     * <p>
     * Podobnie jak w {@link #logBefore(JoinPoint)}, proste typy są logowane wprost,
     * kolekcje są reprezentowane jako ich rozmiar (bez zawartości), a pozostałe
     * obiekty jako nazwa klasy wraz z identyfikatorem tożsamości (hash) — w celu
     * ograniczenia ryzyka zalogowania wrażliwych danych.
     *
     * @param joinPoint punkt przecięcia reprezentujący przechwycone wywołanie metody
     * @param result    wartość zwrócona przez przechwyconą metodę
     */
    @AfterReturning(pointcut = "controllerMethods()", returning = "result")
    public void logAfter(JoinPoint joinPoint, Object result) {
        String resultString = "null";
        if (result != null) {
            if (result instanceof String || result instanceof Number || result instanceof Boolean) {
                resultString = result.toString();
            } else if (result instanceof java.util.Collection<?> col) {
                resultString = "Collection(size=" + col.size() + ")";
            } else {
                resultString = result.getClass().getSimpleName() + "@" + Integer.toHexString(System.identityHashCode(result));
            }
        }

        logger.info("Method: {} returned with value: {}", 
                joinPoint.getSignature().toShortString(), 
                resultString);
    }
}
