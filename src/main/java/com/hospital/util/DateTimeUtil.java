package com.hospital.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Consistent date and time formatting utilities used across models, reports, and GUI.
 */
public final class DateTimeUtil {
    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    public static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    public static final DateTimeFormatter DISPLAY_DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private DateTimeUtil() {
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "-" : date.format(DATE_FMT);
    }

    public static String formatTime(LocalTime time) {
        return time == null ? "-" : time.format(TIME_FMT);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(DATE_TIME_FMT);
    }
}
