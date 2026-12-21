package com.yourname.leetcodetracker.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Topic used to be an enum (fixed at compile time: to add one you'd edit
 * this file and recompile). You asked to be able to add/rename topics from
 * the running app instead, which means the set of topics has to be DATA
 * the program can change at runtime, not a type the compiler bakes in.
 * That's the whole reason this is a plain class now instead of an enum —
 * nothing else about the design changed for any other reason.
 *
 * Identity note: two Topics are "the same" if their names match, ignoring
 * case ("Array" and "array" are one topic, not two) — this is what lets a
 * Set<Topic> on a Problem correctly de-duplicate, and what lets
 * TopicService look a topic up by whatever casing the user types.
 */
public class Topic implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;

    public Topic(String name) {
        setName(name);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Topic name must not be blank");
        }
        this.name = name.trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Topic other)) return false;
        return name.equalsIgnoreCase(other.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name.toLowerCase());
    }

    @Override
    public String toString() {
        return name;
    }

    /**
     * The twenty topics you started with, used once to seed a brand-new
     * topics list on first run (see JsonDataStore). After that first seed,
     * this list is never consulted again — everything from then on lives
     * in the JSON file and can be added to, renamed, or removed from the
     * running app.
     */
    public static java.util.List<Topic> defaults() {
        return java.util.List.of(
                new Topic("Array"),
                new Topic("String"),
                new Topic("Linked List"),
                new Topic("Stack"),
                new Topic("Queue"),
                new Topic("Hash Table"),
                new Topic("Tree"),
                new Topic("Graph"),
                new Topic("Heap"),
                new Topic("Binary Search"),
                new Topic("Two Pointers"),
                new Topic("Sliding Window"),
                new Topic("Recursion"),
                new Topic("Backtracking"),
                new Topic("Dynamic Programming"),
                new Topic("Greedy"),
                new Topic("Sorting"),
                new Topic("Math"),
                new Topic("Bit Manipulation"),
                new Topic("Design")
        );
    }
}
