package com.enuygun.qa.util;

import com.enuygun.qa.config.ConfigManager;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class DateUtils {

    private static final Locale TURKISH = Locale.forLanguageTag("tr-TR");
    private static final DateTimeFormatter SEARCH_FIELD_FORMAT = DateTimeFormatter.ofPattern("dd MMM, EEE", TURKISH);
    private static final DateTimeFormatter DATA_ATTRIBUTE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter CALENDAR_MONTH_YEAR_FORMAT =
            DateTimeFormatter.ofPattern("MMMM yyyy", TURKISH);
    private static final DateTimeFormatter SEARCH_QUERY_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private DateUtils() {
    }

    public static LocalDate today() {
        return LocalDate.now(ConfigManager.getZoneId());
    }

    public static LocalDate fromOffsetDays(int offsetDays) {
        return today().plusDays(offsetDays);
    }

    public static String formatSearchFieldDate(LocalDate date) {
        return SEARCH_FIELD_FORMAT.format(date);
    }

    public static String formatDepartureDataAttribute(LocalDate date) {
        return DATA_ATTRIBUTE_FORMAT.format(date);
    }

    public static String formatCalendarMonthYear(LocalDate date) {
        return CALENDAR_MONTH_YEAR_FORMAT.format(date);
    }

    public static String formatSearchQueryDate(LocalDate date) {
        return SEARCH_QUERY_FORMAT.format(date);
    }
}
