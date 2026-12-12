package lk.acpt.pos.sukiri_pos.exception;

/** Maps to HTTP 401: bad login or wrong current password. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
