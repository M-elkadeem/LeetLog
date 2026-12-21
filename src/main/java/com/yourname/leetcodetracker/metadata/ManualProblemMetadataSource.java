package com.yourname.leetcodetracker.metadata;

import java.util.Optional;

/**
 * "I don't auto-fill anything" implementation. It exists so the rest of the
 * app can depend on ProblemMetadataSource from day one without a real
 * network-calling implementation existing yet -- the seam is there and
 * wired in, just not doing anything clever yet.
 */
public class ManualProblemMetadataSource implements ProblemMetadataSource {
    @Override
    public Optional<ProblemMetadata> fetch(int problemNumber) {
        return Optional.empty();
    }
}
