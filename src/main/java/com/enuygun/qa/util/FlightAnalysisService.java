package com.enuygun.qa.util;

import com.enuygun.qa.model.AirlinePriceStats;
import com.enuygun.qa.model.CostEffectiveFlight;
import com.enuygun.qa.model.FlightCard;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class FlightAnalysisService {

    private static final BigDecimal PRICE_WEIGHT = BigDecimal.valueOf(0.70);
    private static final BigDecimal DURATION_WEIGHT = BigDecimal.valueOf(0.30);
    private static final BigDecimal DIRECT_FLIGHT_BONUS = BigDecimal.valueOf(0.05);

    private FlightAnalysisService() {
    }

    public static List<AirlinePriceStats> calculateAirlineStats(List<FlightCard> cards) {
        return cards.stream()
                .filter(card -> card.price() != null && card.price().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.groupingBy(card ->
                        card.airline() == null || card.airline().isBlank() ? "Unknown" : card.airline()))
                .entrySet()
                .stream()
                .map(FlightAnalysisService::toStats)
                .sorted(Comparator.comparing(AirlinePriceStats::averagePrice))
                .toList();
    }

    private static AirlinePriceStats toStats(Map.Entry<String, List<FlightCard>> entry) {
        List<BigDecimal> prices = entry.getValue().stream()
                .map(FlightCard::price)
                .sorted()
                .toList();

        BigDecimal min = prices.getFirst();
        BigDecimal max = prices.getLast();
        BigDecimal average = prices.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(prices.size()), 2, RoundingMode.HALF_UP);

        return new AirlinePriceStats(entry.getKey(), min, max, average, prices.size());
    }

    public static List<CostEffectiveFlight> findMostCostEffectiveFlights(List<FlightCard> cards, int limit) {
        // Eligible flights must have both a parseable positive price and parseable duration.
        List<FlightCard> eligibleFlights = cards.stream()
                .filter(card -> card.price() != null && card.price().compareTo(BigDecimal.ZERO) > 0)
                .filter(card -> card.durationMinutes().isPresent())
                .toList();

        if (eligibleFlights.isEmpty()) {
            return List.of();
        }

        BigDecimal minPrice = eligibleFlights.stream()
                .map(FlightCard::price)
                .min(Comparator.naturalOrder())
                .orElse(BigDecimal.ZERO);
        BigDecimal maxPrice = eligibleFlights.stream()
                .map(FlightCard::price)
                .max(Comparator.naturalOrder())
                .orElse(BigDecimal.ONE);
        int minDuration = eligibleFlights.stream()
                .mapToInt(card -> card.durationMinutes().orElseThrow())
                .min()
                .orElse(0);
        int maxDuration = eligibleFlights.stream()
                .mapToInt(card -> card.durationMinutes().orElseThrow())
                .max()
                .orElse(1);

        return eligibleFlights.stream()
                .map(card -> toCostEffectiveFlight(card, minPrice, maxPrice, minDuration, maxDuration))
                // Lower score means more cost-effective.
                .sorted(Comparator.comparing(CostEffectiveFlight::score)
                        .thenComparing(item -> item.flight().price())
                        .thenComparing(CostEffectiveFlight::durationMinutes))
                .limit(Math.max(limit, 1))
                .toList();
    }

    private static CostEffectiveFlight toCostEffectiveFlight(
            FlightCard card,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            int minDuration,
            int maxDuration
    ) {
        BigDecimal normalizedPrice = normalize(
                card.price(),
                minPrice,
                maxPrice
        );
        BigDecimal normalizedDuration = normalize(
                BigDecimal.valueOf(card.durationMinutes().orElseThrow()),
                BigDecimal.valueOf(minDuration),
                BigDecimal.valueOf(maxDuration)
        );

        // Weighted score: prioritize price (%70), then duration (%30).
        BigDecimal score = normalizedPrice.multiply(PRICE_WEIGHT)
                .add(normalizedDuration.multiply(DURATION_WEIGHT));

        // Small bonus for direct flights; they are usually preferred when all else is similar.
        if (card.isDirectFlight()) {
            score = score.subtract(DIRECT_FLIGHT_BONUS);
        }

        return new CostEffectiveFlight(
                card,
                score.max(BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP),
                card.durationMinutes().orElseThrow(),
                card.isDirectFlight()
        );
    }

    private static BigDecimal normalize(BigDecimal current, BigDecimal min, BigDecimal max) {
        if (max.compareTo(min) == 0) {
            return BigDecimal.ZERO;
        }
        return current.subtract(min)
                .divide(max.subtract(min), 4, RoundingMode.HALF_UP);
    }

    public static void writeSummary(
            Path target,
            List<AirlinePriceStats> stats,
            List<FlightCard> cards,
            List<CostEffectiveFlight> costEffectiveFlights
    ) {
        StringBuilder builder = new StringBuilder();
        builder.append("Flight count: ").append(cards.size()).append(System.lineSeparator());
        builder.append(System.lineSeparator());

        for (AirlinePriceStats stat : stats) {
            builder.append(stat.airline())
                    .append(" -> min: ").append(stat.minPrice())
                    .append(" TL, avg: ").append(stat.averagePrice())
                    .append(" TL, max: ").append(stat.maxPrice())
                    .append(" TL, flights: ").append(stat.flightCount())
                    .append(System.lineSeparator());
        }

        builder.append(System.lineSeparator());
        builder.append("Most cost-effective flights").append(System.lineSeparator());

        if (costEffectiveFlights.isEmpty()) {
            builder.append("No eligible flights were found for cost-effectiveness scoring.")
                    .append(System.lineSeparator());
        } else {
            int rank = 1;
            for (CostEffectiveFlight item : costEffectiveFlights) {
                FlightCard flight = item.flight();
                builder.append(rank++)
                        .append(". ")
                        .append(flight.airline())
                        .append(" | ")
                        .append(flight.route())
                        .append(" | dep: ")
                        .append(flight.departureTime())
                        .append(" | duration: ")
                        .append(item.durationMinutes())
                        .append(" min | price: ")
                        .append(flight.price())
                        .append(" TL | direct: ")
                        .append(item.directFlight())
                        .append(" | score: ")
                        .append(item.score())
                        .append(System.lineSeparator());
            }
        }

        try {
            Files.writeString(target, builder, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write analysis summary to " + target, exception);
        }
    }

    public static void writeCostEffectiveFlights(Path target, List<CostEffectiveFlight> costEffectiveFlights) {
        StringBuilder builder = new StringBuilder();
        builder.append("rank,airline,route,departure_time,arrival_time,duration_minutes,price,connection_info,direct,score")
                .append(System.lineSeparator());

        int rank = 1;
        for (CostEffectiveFlight item : costEffectiveFlights) {
            FlightCard flight = item.flight();
            builder.append(rank++).append(',')
                    .append(escapeCsv(flight.airline())).append(',')
                    .append(escapeCsv(flight.route())).append(',')
                    .append(escapeCsv(flight.departureTime())).append(',')
                    .append(escapeCsv(flight.arrivalTime())).append(',')
                    .append(item.durationMinutes()).append(',')
                    .append(flight.price() == null ? "" : flight.price().toPlainString()).append(',')
                    .append(escapeCsv(flight.connectionInfo())).append(',')
                    .append(item.directFlight()).append(',')
                    .append(item.score().toPlainString())
                    .append(System.lineSeparator());
        }

        try {
            Files.writeString(target, builder, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write cost-effective flight report to " + target, exception);
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) {
            return "\"\"";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
