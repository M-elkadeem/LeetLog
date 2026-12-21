package com.yourname.leetcodetracker.metadata;

import java.util.Optional;

/**
 * The seam the plan asked for. Right now the only implementation
 * (ManualProblemMetadataSource) always returns empty — meaning "I don't
 * know, you type it in yourself." Phase 3 adds a second implementation
 * (something like LeetCodeGraphQlMetadataSource) that actually calls
 * LeetCode's API.
 *
 * Nothing above this interface — not ProblemService, not the console menu,
 * not later the JavaFX controller — needs to change when that happens.
 * Whoever constructs the app just hands it a different
 * ProblemMetadataSource implementation, exactly the same "swap at the
 * construction site" trick used for ProblemRepository.
 */
public interface ProblemMetadataSource {
    Optional<ProblemMetadata> fetch(int problemNumber);
}
