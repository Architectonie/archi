package org.artec.doma;

public class ArcEventParseException extends Exception {

    private static final long serialVersionUID = 1L;

	/**
     * Constructs a {@code EventParseException} with {@code null}
     * as its error detail message.
     */
    public ArcEventParseException() {
        super();
    }

    /**
     * Constructs a {@code EventParseException} with the specified detail message.
     *
     * @param message
     *        The detail message (which is saved for later retrieval
     *        by the {@link #getMessage()} method)
     */
    public ArcEventParseException(String message) {
        super(message);
    }

    /**
     * Constructs a {@code EventParseException} with the specified detail message
     * and cause.
     *
     * @param message
     *        The detail message (which is saved for later retrieval
     *        by the {@link #getMessage()} method)
     *
     * @param cause
     *        The cause (which is saved for later retrieval by the
     *        {@link #getCause()} method).  (A null value is permitted,
     *        and indicates that the cause is nonexistent or unknown.)
     *
     */
    public ArcEventParseException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Constructs a {@code EventParseException} with the specified cause and a
     * detail message of {@code (cause==null ? null : cause.toString())}
     * (which typically contains the class and detail message of {@code cause}).
     * This constructor is useful for exceptions that are little more
     * than wrappers for other throwables.
     *
     * @param cause
     *        The cause (which is saved for later retrieval by the
     *        {@link #getCause()} method).  (A null value is permitted,
     *        and indicates that the cause is nonexistent or unknown.)
     *
     */
    public ArcEventParseException(Throwable cause) {
        super(cause);
    }

}
