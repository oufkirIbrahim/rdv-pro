package app.slotly.shared;

/** La demande est bien formée mais contredit les données existantes : traduite en HTTP 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
