package ma.upf.info5.medbook.exception;

/** Regle metier non respectee : horaires d'ouverture, date passee... (HTTP 400). */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
