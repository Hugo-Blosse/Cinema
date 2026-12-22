package zti.kino.model;

/**
 * Rola użytkownika w systemie, używana przy autoryzacji ({@code @PreAuthorize},
 * {@link User#getAuthorities()}).
 * <ul>
 *     <li>{@link #USER} — zarejestrowany użytkownik: może rezerwować miejsca,
 *     przeglądać i anulować własne rezerwacje.</li>
 *     <li>{@link #ADMIN} — administrator: zarządza filmami i seansami, ma wgląd
 *     we wszystkie rezerwacje.</li>
 * </ul>
 */
public enum Role {
    USER, ADMIN
}