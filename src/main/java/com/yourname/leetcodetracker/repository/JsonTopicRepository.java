package com.yourname.leetcodetracker.repository;

import com.yourname.leetcodetracker.model.Topic;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Mirrors JsonProblemRepository exactly, but for the topic list inside the
 * same shared JsonDataStore. Having two small, parallel repository classes
 * that both delegate to one shared store is preferable to one class doing
 * both jobs: each still only knows about the one kind of data it's
 * responsible for (Single Responsibility), and the sharing is isolated to
 * JsonDataStore where it belongs.
 */
public class JsonTopicRepository implements TopicRepository {

    private final JsonDataStore store;

    public JsonTopicRepository(JsonDataStore store) {
        this.store = store;
    }

    @Override
    public void save(Topic topic) {
        store.topics().removeIf(existing -> existing.equals(topic));
        store.topics().add(topic);
        store.persist();
    }

    @Override
    public void delete(String name) {
        store.topics().removeIf(existing -> existing.getName().equalsIgnoreCase(name));
        store.persist();
    }

    @Override
    public Optional<Topic> findByName(String name) {
        return store.topics().stream()
                .filter(t -> t.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    @Override
    public List<Topic> findAll() {
        return new ArrayList<>(store.topics());
    }
}
