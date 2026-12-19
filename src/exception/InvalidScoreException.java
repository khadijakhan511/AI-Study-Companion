package exception;

/** Checked exception thrown when assessment marks break the validation rules. */
public class InvalidScoreException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidScoreException(String message) {
        super(message);
    }
}
