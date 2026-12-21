package com.yourname.leetcodetracker.repository;

import com.yourname.leetcodetracker.model.Problem;

import java.util.List;
import java.util.Optional;

/**
 * The service layer (and anything above it) talks to THIS interface, never
 * to JsonProblemRepository or SerializedProblemRepository directly. That's
 * the Dependency Inversion half of SOLID: high-level code (ProblemService)
 * doesn't depend on low-level detail (how bytes get to disk) — both depend
 * on this abstraction instead. The payoff: swapping storage formats, or
 * writing a test that uses a fake in-memory repository, never touches
 * ProblemService.
 */
public interface ProblemRepository {
    void save(Problem p);
    void delete(int number);
    Optional<Problem> findByNumber(int number);
    List<Problem> findAll();
}
