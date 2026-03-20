package com.enuygun.qa.util;

import com.enuygun.qa.model.FlightCard;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class CsvUtils {

    private CsvUtils() {
    }

    public static void writeFlights(Path target, List<FlightCard> cards) {
        StringBuilder csv = new StringBuilder();
        csv.append("airline,route,departure_time,arrival_time,duration,connection_info,raw_price,price,raw_text")
                .append(System.lineSeparator());

        for (FlightCard card : cards) {
            csv.append(escape(card.airline())).append(',')
                    .append(escape(card.route())).append(',')
                    .append(escape(card.departureTime())).append(',')
                    .append(escape(card.arrivalTime())).append(',')
                    .append(escape(card.duration())).append(',')
                    .append(escape(card.connectionInfo())).append(',')
                    .append(escape(card.rawPrice())).append(',')
                    .append(escape(card.price() == null ? "" : card.price().toPlainString())).append(',')
                    .append(escape(card.rawText()))
                    .append(System.lineSeparator());
        }

        try {
            Files.writeString(target, csv, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write CSV file to " + target, exception);
        }
    }

    private static String escape(String value) {
        if (value == null) {
            return "\"\"";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}

