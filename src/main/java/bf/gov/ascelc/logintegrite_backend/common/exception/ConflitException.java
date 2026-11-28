package bf.gov.ascelc.logintegrite_backend.common.exception;

/** La demande est correcte mais contredit ce qui existe deja (doublon). */
public class ConflitException extends IllegalStateException {
    public ConflitException(String message) {
        super(message);
    }
}
