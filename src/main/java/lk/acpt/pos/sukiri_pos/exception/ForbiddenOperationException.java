package lk.acpt.pos.sukiri_pos.exception;

/** Maps to HTTP 403: the user's role may not perform this action on this record. */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
