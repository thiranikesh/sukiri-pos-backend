package lk.acpt.pos.sukiri_pos.exception;

/** Maps to HTTP 409: a business rule is violated (order not open, stock below zero, ...). */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
