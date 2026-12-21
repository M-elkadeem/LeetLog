package com.yourname.leetcodetracker.service;

/**
 * Thrown by ProblemService when you try to add a problem number that
 * already exists.
 *
 * Why a dedicated exception class instead of just `throw new
 * RuntimeException("duplicate!")`: a caller (the console menu today, a
 * JavaFX dialog tomorrow) can catch THIS specific type and show "that
 * problem's already logged" instead of a generic crash message — catch
 * blocks can discriminate by exception type, so the type itself carries
 * meaning. A raw RuntimeException forces callers to either catch
 * everything (including bugs you'd rather not swallow) or nothing.
 */
public class DuplicateProblemException extends RuntimeException {
    public DuplicateProblemException(int number) {
        super("A problem with number " + number + " already exists");
    }
}
