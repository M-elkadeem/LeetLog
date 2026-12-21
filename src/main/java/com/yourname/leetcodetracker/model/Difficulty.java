package com.yourname.leetcodetracker.model;

/**
 * An enum rather than a String or int: the set of difficulties is fixed and
 * known in advance, so the compiler checks it for us. A typo'd String like
 * "Easyy" would only fail at runtime (or silently corrupt data); an enum
 * literal that doesn't exist won't even compile.
 */
public enum Difficulty {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard");

    // Java enums are full classes, not just named ints like in C++ — they
    // can carry per-constant state and behavior. Here each constant carries
    // its own display string.
    private final String displayName;

    Difficulty(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
