package com.yourname.leetcodetracker.repository;

import com.yourname.leetcodetracker.model.Topic;

import java.util.List;
import java.util.Optional;

/**
 * Same role as ProblemRepository, but for the topic list. Kept as its own
 * interface rather than folded into ProblemRepository, because "persist a
 * topic" and "persist a problem" are different responsibilities that
 * happen to share one file on disk right now -- that sharing is a storage
 * DETAIL (see JsonDataStore), not something the rest of the app should
 * know or care about.
 */
public interface TopicRepository {
    void save(Topic topic);
    void delete(String name);
    Optional<Topic> findByName(String name);
    List<Topic> findAll();
}
