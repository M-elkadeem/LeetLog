package com.yourname.leetcodetracker.repository;

import com.yourname.leetcodetracker.model.Problem;

import java.io.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The "for practice" implementation, using Java's built-in Serializable
 * instead of a JSON library. Same ProblemRepository contract, same
 * load-all/rewrite-all strategy as the JSON version — the point of this
 * class is to let you FEEL the difference between the two approaches, not
 * to introduce new logic.
 *
 * For this to compile, Problem (and Difficulty/Topic, which it contains)
 * must implement java.io.Serializable. That's a marker interface — no
 * methods to implement — that just tells the JVM "objects of this class are
 * allowed to be turned into a byte stream." Enums implement Serializable
 * automatically, so only Problem needed the "implements Serializable" added.
 *
 * serialVersionUID, explained: when you serialize an object, Java writes a
 * version number alongside the bytes so that later, on deserialization, it
 * can check "is the class definition reading this file the SAME SHAPE as
 * the one that wrote it?" If you don't declare serialVersionUID yourself,
 * the JVM computes one automatically from the class's structure (fields,
 * methods, etc.) — which means it CHANGES whenever you so much as add a
 * field. That's the exact downside you asked about:
 *
 *   1. You serialize some Problems today -> .ser file contains
 *      serialVersionUID = (say) 4271990123456789L, computed from today's
 *      Problem shape.
 *   2. Next month you add a new field to Problem (say, a "tags" list).
 *      The auto-computed serialVersionUID changes, because the class
 *      shape changed.
 *   3. You try to load the OLD .ser file with the NEW class. The JVM
 *      compares the UID stored in the file against the UID of the class
 *      now on the classpath. They don't match ->
 *      InvalidClassException at runtime, and your old data is
 *      unreadable — not corrupted, just locked out, because Java refuses
 *      to guess whether the old bytes are still compatible with the new
 *      shape.
 *
 * Declaring serialVersionUID explicitly (as a fixed constant, which we do
 * below) doesn't prevent that mismatch from being POSSIBLE, but it at least
 * makes the version number stable and under your control instead of
 * silently drifting every time you touch the class — and it's the exact
 * reason production code basically never lets this field grow new
 * properties without a migration plan. This is also, concretely, why the
 * JSON repository is the one you'll actually keep using: a JSON file has no
 * such version lock — Gson just leaves a missing field as its default
 * value — so adding fields to Problem later won't strand your existing
 * problems.json data the way it would a .ser file.
 */
public class SerializedProblemRepository implements ProblemRepository {

    private final File file;
    private final List<Problem> problems;

    public SerializedProblemRepository(Path file) {
        this.file = file.toFile();
        this.problems = new ArrayList<>(loadFromDisk());
    }

    @SuppressWarnings("unchecked")
    private List<Problem> loadFromDisk() {
        if (!file.exists()) {
            return new ArrayList<>();
        }
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            return (List<Problem>) in.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new RepositoryException("Failed to load problems from " + file, e);
        }
    }

    private void saveToDisk() {
        try {
            File parent = file.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file))) {
                out.writeObject(new ArrayList<>(problems));
            }
        } catch (IOException e) {
            throw new RepositoryException("Failed to save problems to " + file, e);
        }
    }

    @Override
    public void save(Problem p) {
        problems.removeIf(existing -> existing.getNumber() == p.getNumber());
        problems.add(p);
        saveToDisk();
    }

    @Override
    public void delete(int number) {
        problems.removeIf(existing -> existing.getNumber() == number);
        saveToDisk();
    }

    @Override
    public Optional<Problem> findByNumber(int number) {
        return problems.stream()
                .filter(p -> p.getNumber() == number)
                .findFirst();
    }

    @Override
    public List<Problem> findAll() {
        return new ArrayList<>(problems);
    }
}
