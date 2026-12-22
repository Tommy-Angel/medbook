package ma.upf.info5.medbook.exception;

/** Conflit metier : double reservation, email deja utilise... (HTTP 409). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
