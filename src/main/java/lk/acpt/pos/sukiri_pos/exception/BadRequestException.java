package lk.acpt.pos.sukiri_pos.exception;

/** Maps to HTTP 400. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
