package com.yourname.leetcodetracker.repository;

/**
 * Unchecked on purpose. A checked exception here would force every single
 * caller up the chain (service layer, console menu, later the JavaFX
 * controllers) to either catch it or declare "throws" all the way up —
 * for a failure that's almost always unrecoverable (disk full, file
 * permissions, corrupted JSON) and that calling code can't meaningfully
 * "handle" anyway beyond showing the user an error. Unchecked exceptions
 * are the right call when the only sane response to a failure is "stop and
 * report it," not "catch it and keep going differently."
 */
public class RepositoryException extends RuntimeException {
    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
