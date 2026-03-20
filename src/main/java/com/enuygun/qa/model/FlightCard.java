package com.enuygun.qa.model;

import com.enuygun.qa.util.TextUtils;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record FlightCard(
        String airline,
        String route,
        String departureTime,
        String arrivalTime,
        String duration,
        String connectionInfo,
        String rawPrice,
        BigDecimal price,
        String rawText
) {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("H:mm");
    private static final Pattern DURATION_HOURS_PATTERN = Pattern.compile("(\\d+)\\s*(?:sa|saat|h)");
    private static final Pattern DURATION_MINUTES_PATTERN = Pattern.compile("(\\d+)\\s*(?:dk|min)");

    public Optional<LocalTime> departureLocalTime() {
        if (departureTime == null || departureTime.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(LocalTime.parse(departureTime, TIME_FORMATTER));
    }

    public boolean matchesAirline(String expectedAirline) {
        return TextUtils.containsNormalized(airline + " " + rawText, expectedAirline);
    }

    public boolean matchesRoute(String origin, String destination) {
        return TextUtils.containsNormalized(route + " " + rawText, origin)
                && TextUtils.containsNormalized(route + " " + rawText, destination);
    }

    public boolean isWithin(TimeRange timeRange) {
        return departureLocalTime().map(timeRange::contains).orElse(false);
    }

    public OptionalInt durationMinutes() {
        if (duration == null || duration.isBlank()) {
            return OptionalInt.empty();
        }

        int totalMinutes = 0;

        Matcher hourMatcher = DURATION_HOURS_PATTERN.matcher(duration);
        if (hourMatcher.find()) {
            totalMinutes += Integer.parseInt(hourMatcher.group(1)) * 60;
        }

        Matcher minuteMatcher = DURATION_MINUTES_PATTERN.matcher(duration);
        if (minuteMatcher.find()) {
            totalMinutes += Integer.parseInt(minuteMatcher.group(1));
        }

        return totalMinutes == 0 ? OptionalInt.empty() : OptionalInt.of(totalMinutes);
    }

    public boolean isDirectFlight() {
        return TextUtils.containsNormalized(connectionInfo + " " + rawText, "direkt")
                || TextUtils.containsNormalized(connectionInfo + " " + rawText, "aktarmasiz");
    }
}
