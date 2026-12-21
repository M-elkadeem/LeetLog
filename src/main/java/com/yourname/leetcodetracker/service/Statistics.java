package com.yourname.leetcodetracker.service;

import com.yourname.leetcodetracker.model.Difficulty;
import com.yourname.leetcodetracker.model.Topic;

import java.util.Map;

/**
 * A snapshot of computed numbers — nothing in here is ever mutated once
 * built, it's just handed back to whoever asked (the console menu now, a
 * JavaFX stats panel later). That's exactly the "immutable bundle of data,
 * no behavior" case where a record is the right tool (contrast this with
 * Problem, which is a plain class because IT needs validation and
 * mutation — see the comment at the bottom of Problem.java).
 */
public record Statistics(
        int totalSolved,
        Map<Difficulty, Long> countByDifficulty,
        Map<Topic, Long> countByTopic,
        long optimalPendingCount,
        long needsReviewCount,
        int currentStreak,
        int longestStreak
) {}
