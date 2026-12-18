package com.hospital.queue;

/**
 * Priority level for checked-in patients in the live queue.
 */
public enum QueuePriority {
    EMERGENCY("Emergency", 1, "E"),
    URGENT("Urgent", 2, "U"),
    NORMAL("Normal", 3, "N");

    private final String displayName;
    private final int rank;
    private final String tokenPrefix;

    QueuePriority(String displayName, int rank, String tokenPrefix) {
        this.displayName = displayName;
        this.rank = rank;
        this.tokenPrefix = tokenPrefix;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getRank() {
        return rank;
    }

    public String getTokenPrefix() {
        return tokenPrefix;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
