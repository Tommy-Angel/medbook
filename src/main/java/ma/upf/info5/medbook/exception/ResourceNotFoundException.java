package ma.upf.info5.medbook.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String ressource, Long id) {
        super(ressource + " introuvable (id=" + id + ")");
    }
}
