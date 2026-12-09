package com.baturasys.domain.handler;

/**
 * Thrown by a handler when a request can't be carried out (invalid input,
 * wrong status, not allowed ...). The message is safe to show to the user.
 */
public class HandlerException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public HandlerException(String message) {
        super(message);
    }

    /** Throws a HandlerException with this message when the condition is true. */
    static void failIf(boolean condition, String message) {
        if (condition) throw new HandlerException(message);
    }
}
