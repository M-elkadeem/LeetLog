package com.yourname.leetcodetracker.service;

import com.yourname.leetcodetracker.model.Problem;
import com.yourname.leetcodetracker.model.Topic;
import com.yourname.leetcodetracker.repository.ProblemRepository;
import com.yourname.leetcodetracker.repository.TopicRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Business rules for the topic list, separate from ProblemService because
 * it's a genuinely separate responsibility: ProblemService enforces rules
 * ABOUT a problem, TopicService enforces rules about the tag vocabulary
 * problems are allowed to use. It depends on BOTH repositories, though,
 * because two of its rules only make sense by looking at problems:
 *   - deleteTopic must check whether any Problem still references the
 *     topic (needs ProblemRepository)
 *   - renameTopic must update every Problem that references the old name
 *     so they don't end up pointing at a topic that no longer exists
 *     (also needs ProblemRepository)
 */
public class TopicService {

    private final TopicRepository topicRepository;
    private final ProblemRepository problemRepository;

    public TopicService(TopicRepository topicRepository, ProblemRepository problemRepository) {
        this.topicRepository = topicRepository;
        this.problemRepository = problemRepository;
    }

    public List<Topic> listTopics() {
        return topicRepository.findAll();
    }

    public Topic addTopic(String name) {
        if (topicRepository.findByName(name).isPresent()) {
            throw new IllegalArgumentException("Topic '" + name + "' already exists");
        }
        Topic topic = new Topic(name);
        topicRepository.save(topic);
        return topic;
    }

    /**
     * Renames a topic AND cascades the rename onto every Problem that uses
     * it, so nothing is left pointing at a name that no longer exists in
     * the topic list. Without this cascade, Problem.getTopics() could
     * return a Topic object whose name was never renamed, out of sync with
     * the topic list — exactly the kind of silent data-integrity bug the
     * single-owner JsonDataStore and this cascading logic exist to avoid.
     */
    public Topic renameTopic(String oldName, String newName) {
        Topic topic = topicRepository.findByName(oldName)
                .orElseThrow(() -> new IllegalArgumentException("No topic named '" + oldName + "'"));
        if (!oldName.equalsIgnoreCase(newName) && topicRepository.findByName(newName).isPresent()) {
            throw new IllegalArgumentException("Topic '" + newName + "' already exists");
        }

        for (Problem problem : problemRepository.findAll()) {
            if (problem.getTopics().contains(topic)) {
                Set<Topic> updated = new HashSet<>(problem.getTopics());
                updated.remove(topic);
                updated.add(new Topic(newName));
                problem.setTopics(updated);
                problemRepository.save(problem);
            }
        }

        topicRepository.delete(oldName);
        Topic renamed = new Topic(newName);
        topicRepository.save(renamed);
        return renamed;
    }

    /**
     * Blocks deleting a topic that's still tagged on at least one problem
     * (the rule from our conversation) rather than silently leaving those
     * problems referencing a topic that's vanished from the topic list.
     */
    public void deleteTopic(String name) {
        Topic topic = topicRepository.findByName(name)
                .orElseThrow(() -> new IllegalArgumentException("No topic named '" + name + "'"));

        long inUseCount = problemRepository.findAll().stream()
                .filter(p -> p.getTopics().contains(topic))
                .count();
        if (inUseCount > 0) {
            throw new TopicInUseException(name, (int) inUseCount);
        }
        topicRepository.delete(name);
    }
}
