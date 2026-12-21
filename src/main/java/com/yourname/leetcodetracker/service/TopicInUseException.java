package com.yourname.leetcodetracker.service;

/**
 * Thrown by TopicService.deleteTopic when at least one Problem still
 * references the topic being deleted. This is the rule we agreed on: a
 * topic in use can't just vanish out from under problems that reference
 * it, since that would leave those problems pointing at a topic that no
 * longer exists anywhere. The caller has to re-tag those problems first
 * (or rename the topic instead of deleting it).
 */
public class TopicInUseException extends RuntimeException {
    public TopicInUseException(String topicName, int problemCount) {
        super("Topic '" + topicName + "' is still used by " + problemCount +
                " problem(s) — re-tag or delete those first, or rename the topic instead");
    }
}
