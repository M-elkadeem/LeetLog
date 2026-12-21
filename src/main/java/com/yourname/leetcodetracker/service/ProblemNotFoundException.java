package com.yourname.leetcodetracker.service;

/**
 * Thrown when an operation (update, delete, markOptimalDone...) refers to a
 * problem number that doesn't exist. Same reasoning as
 * DuplicateProblemException: a specific type lets calling code tell
 * "you asked for something that isn't there" apart from "something broke."
 */
public class ProblemNotFoundException extends RuntimeException {
    public ProblemNotFoundException(int number) {
        super("No problem found with number " + number);
    }
}
