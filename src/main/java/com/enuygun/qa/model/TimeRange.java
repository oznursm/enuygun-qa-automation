package com.enuygun.qa.model;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public record TimeRange(LocalTime from, LocalTime to) {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    public TimeRange {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Time range boundaries must not be null");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("from must be before or equal to to");
        }
    }

    public boolean contains(LocalTime value) {
        return (value.equals(from) || value.isAfter(from))
                && (value.equals(to) || value.isBefore(to));
    }

    public String uiLabel() {
        return FORMATTER.format(from) + " - " + FORMATTER.format(to);
    }
}

