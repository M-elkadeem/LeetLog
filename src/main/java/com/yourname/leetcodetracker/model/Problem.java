package com.yourname.leetcodetracker.model;

// HARD RULE: nothing in model/, repository/, service/ or metadata/ may
// import javafx.*. Phase 2 adds a ui/ package — that is the ONLY place
// JavaFX is allowed. If autocomplete ever offers you a "javafx..." import
// in this file, that's a sign something is coupling the data layer to the
// future UI layer — don't take it.

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * A single solved (or attempted) LeetCode problem.
 *
 * Design choice: `number` is the object's identity and has no setter. Once a
 * Problem exists, its number can't change — if you solved a different
 * problem, that's a different Problem, not an edit to this one. Everything
 * else about a problem (title, notes, whether the optimal solution is still
 * pending...) genuinely changes over time, so those get setters. This
 * mirrors how a database primary key works: immutable identity, mutable
 * attributes.
 */
public class Problem implements Serializable {

    // See SerializedProblemRepository.java for a full explanation of why this
    // is declared explicitly rather than left for the JVM to auto-compute.
    private static final long serialVersionUID = 1L;

    // --- identity: set once, never changes ---
    private final int number;

    // --- mutable attributes ---
    private String title;
    private Difficulty difficulty;
    private Set<Topic> topics;
    private LocalDate dateSolved;
    private String timeComplexity;
    private String spaceComplexity;
    private boolean optimalPending;
    private boolean needsReview;
    private String notes;
    private String url;

    public Problem(int number,
                   String title,
                   Difficulty difficulty,
                   Set<Topic> topics,
                   LocalDate dateSolved,
                   String timeComplexity,
                   String spaceComplexity,
                   boolean optimalPending,
                   boolean needsReview,
                   String notes,
                   String url) {
        // Validating in the constructor means it is IMPOSSIBLE to ever hold
        // a Problem instance that violates its own invariants — there is no
        // code path that produces a half-built invalid object ("designing
        // illegal states unrepresentable").
        if (number <= 0) {
            throw new IllegalArgumentException("Problem number must be positive, was: " + number);
        }
        this.number = number;

        setTitle(title);
        setDifficulty(difficulty);
        setTopics(topics);
        setDateSolved(dateSolved);
        this.timeComplexity = timeComplexity;
        this.spaceComplexity = spaceComplexity;
        this.optimalPending = optimalPending;
        this.needsReview = needsReview;
        this.notes = (notes == null) ? "" : notes; // "may be empty" -> normalize null to "", never store null
        this.url = url;
    }

    public int getNumber() {
        return number;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title must not be blank");
        }
        this.title = title;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = Objects.requireNonNull(difficulty, "difficulty must not be null");
    }

    /**
     * Returns an unmodifiable view, not the live internal Set. If callers
     * could get the real reference back, they could add/remove topics
     * without the Problem ever re-checking "at least one" — the invariant
     * would only hold right after construction, not afterward. This is the
     * standard "defensive copy on the way out" pattern that keeps
     * encapsulation meaningful instead of decorative.
     */
    public Set<Topic> getTopics() {
        return Collections.unmodifiableSet(topics);
    }

    public void setTopics(Set<Topic> topics) {
        if (topics == null || topics.isEmpty()) {
            throw new IllegalArgumentException("A problem must have at least one topic");
        }
        // Topic used to be an enum, which let us use EnumSet (a bitset under
        // the hood -- cheaper than a HashSet for a fixed, small, known set of
        // constants). Now that topics are runtime data (see Topic.java), a
        // plain HashSet is the right structure -- EnumSet only works for enum
        // types. Copying into a NEW HashSet (rather than storing the caller's
        // own Set reference) is still the defensive copy on the way IN, same
        // reasoning as before.
        this.topics = new HashSet<>(topics);
    }

    public LocalDate getDateSolved() {
        return dateSolved;
    }

    public void setDateSolved(LocalDate dateSolved) {
        Objects.requireNonNull(dateSolved, "dateSolved must not be null");
        if (dateSolved.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("dateSolved cannot be in the future: " + dateSolved);
        }
        this.dateSolved = dateSolved;
    }

    public String getTimeComplexity() {
        return timeComplexity;
    }

    public void setTimeComplexity(String timeComplexity) {
        this.timeComplexity = timeComplexity;
    }

    public String getSpaceComplexity() {
        return spaceComplexity;
    }

    public void setSpaceComplexity(String spaceComplexity) {
        this.spaceComplexity = spaceComplexity;
    }

    public boolean isOptimalPending() {
        return optimalPending;
    }

    public void setOptimalPending(boolean optimalPending) {
        this.optimalPending = optimalPending;
    }

    /**
     * Separate from optimalPending on purpose: "I haven't found the optimal
     * solution yet" and "I want to come back and re-look at this one" are
     * different reasons to revisit a problem (one is about the solution's
     * quality, the other about your own understanding of it) — folding them
     * into one boolean would lose that distinction when you filter later.
     */
    public boolean isNeedsReview() {
        return needsReview;
    }

    public void setNeedsReview(boolean needsReview) {
        this.needsReview = needsReview;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = (notes == null) ? "" : notes;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * Two Problems are "the same" if they represent the same LeetCode
     * problem number — not if every field matches. This is an identity
     * equals, matching the choice that `number` is the entity's key. It's
     * what lets repository.findByNumber / Set<Problem> dedup behave
     * sanely, and it's the kind of equals() a JPA @Entity would also use.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Problem other)) return false;
        return number == other.number;
    }

    @Override
    public int hashCode() {
        return Objects.hash(number);
    }

    @Override
    public String toString() {
        return "Problem{" +
                "number=" + number +
                ", title='" + title + '\'' +
                ", difficulty=" + difficulty +
                ", topics=" + topics +
                ", optimalPending=" + optimalPending +
                ", needsReview=" + needsReview +
                '}';
    }

    /*
     * WHAT THIS WOULD LOOK LIKE AS A RECORD, AND WHY WE DIDN'T:
     *
     *     public record Problem(
     *         int number, String title, Difficulty difficulty,
     *         Set<Topic> topics, LocalDate dateSolved,
     *         String timeComplexity, String spaceComplexity,
     *         boolean optimalPending, boolean needsReview,
     *         String notes, String url
     *     ) {}
     *
     * A record is the right tool when a type is just an immutable bundle of
     * data with no behavior of its own — compiler-generated constructor,
     * getters (named number() not getNumber()), equals/hashCode/toString,
     * all fields final, no setters. Good fit for ProblemMetadata later
     * (plain DTO, no validation, no mutation).
     *
     * Problem doesn't fit: it needs (a) validation on construction AND on
     * every later mutation (setTitle, setTopics, etc. all re-check
     * invariants), (b) identity-based equals() instead of the all-fields
     * equals() a record generates, and (c) real mutable state, since
     * markOptimalDone() and editing notes are in-place updates, not
     * "replace the whole object." Records give you none of that. Rule of
     * thumb: data with rules and/or mutation -> class; data that's just
     * data -> record.
     */
}
