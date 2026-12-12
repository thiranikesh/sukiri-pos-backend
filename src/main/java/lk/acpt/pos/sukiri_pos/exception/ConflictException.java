package lk.acpt.pos.sukiri_pos.exception;

/** Maps to HTTP 409: duplicate value or occupied resource (e.g. table already has an open order). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
