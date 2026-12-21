package com.yourname.leetcodetracker.repository;

import com.yourname.leetcodetracker.model.Problem;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The implementation you'll actually use day to day. It no longer owns a
 * file directly -- it operates on the problems list inside a shared
 * JsonDataStore, which is also where the topic list lives (see
 * JsonDataStore's javadoc for why topics and problems have to share one
 * owner when they share one file).
 *
 * Design choice unchanged from before: the whole problems list is kept in
 * memory and the file is rewritten on every save()/delete(). Fine at this
 * scale; a real multi-user system would instead touch only the changed
 * row in a database.
 */
public class JsonProblemRepository implements ProblemRepository {

    private final JsonDataStore store;

    public JsonProblemRepository(JsonDataStore store) {
        this.store = store;
    }

    @Override
    public void save(Problem p) {
        store.problems().removeIf(existing -> existing.getNumber() == p.getNumber());
        store.problems().add(p);
        store.persist();
    }

    @Override
    public void delete(int number) {
        store.problems().removeIf(existing -> existing.getNumber() == number);
        store.persist();
    }

    @Override
    public Optional<Problem> findByNumber(int number) {
        return store.problems().stream()
                .filter(p -> p.getNumber() == number)
                .findFirst();
    }

    @Override
    public List<Problem> findAll() {
        // Defensive copy: don't hand out the store's live internal list.
        return new ArrayList<>(store.problems());
    }
}
