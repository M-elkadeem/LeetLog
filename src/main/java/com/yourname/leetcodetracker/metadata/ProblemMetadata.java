package com.yourname.leetcodetracker.metadata;

import com.yourname.leetcodetracker.model.Difficulty;
import com.yourname.leetcodetracker.model.Topic;

import java.util.Set;

/**
 * Just the fields LeetCode itself could tell you about a problem — title,
 * difficulty, topics. Everything else on Problem (your notes, your
 * complexity analysis, whether you still need to review it) is YOUR data,
 * not LeetCode's, so it has no place here.
 *
 * A plain DTO with no validation and no mutation -> record, same reasoning
 * as Statistics. Contrast with Problem, which needs both.
 */
public record ProblemMetadata(String title, Difficulty difficulty, Set<Topic> topics) {}
