package com.hospital.util;

import java.util.Collection;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Generates clean, human-readable sequential IDs (e.g., PAT-1001, DOC-1002, APT-1003).
 * Computes the next ID from existing IDs so IDs remain unique across application restarts.
 */
public final class IdGenerator {
    private static final Pattern TRAILING_NUMBER = Pattern.compile("(\\d+)$");

    private IdGenerator() {
    }

    public static String nextId(String prefix, Collection<String> existingIds) {
        int max = 1000;
        if (existingIds != null) {
            for (String id : existingIds) {
                if (id != null && id.startsWith(prefix + "-")) {
                    Matcher matcher = TRAILING_NUMBER.matcher(id);
                    if (matcher.find()) {
                        try {
                            int num = Integer.parseInt(matcher.group(1));
                            if (num > max) {
                                max = num;
                            }
                        } catch (NumberFormatException ignored) {
                            // Ignore non-numeric suffixes
                        }
                    }
                }
            }
        }
        return prefix + "-" + (max + 1);
    }
}
