package app.slotly.shared;

/** La ressource demandée n'existe pas : traduite en HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
