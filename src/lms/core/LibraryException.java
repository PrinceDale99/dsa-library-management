package lms.core;

/** Thrown when a library operation is not allowed (the message is shown to the user). */
public class LibraryException extends RuntimeException {
    public LibraryException(String message) {
        super(message);
    }
}
