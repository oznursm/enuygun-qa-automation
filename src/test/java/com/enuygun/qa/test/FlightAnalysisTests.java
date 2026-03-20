package com.enuygun.qa.test;

import com.enuygun.qa.config.ConfigManager;
import com.enuygun.qa.core.BaseTest;
import com.enuygun.qa.model.AirlinePriceStats;
import com.enuygun.qa.model.CostEffectiveFlight;
import com.enuygun.qa.model.FlightCard;
import com.enuygun.qa.model.SearchCriteria;
import com.enuygun.qa.page.FlightResultsPage;
import com.enuygun.qa.util.ArtifactPaths;
import com.enuygun.qa.util.ChartUtils;
import com.enuygun.qa.util.CsvUtils;
import com.enuygun.qa.util.DateUtils;
import com.enuygun.qa.util.FlightAnalysisService;
import com.enuygun.qa.util.RetryAnalyzer;
import com.enuygun.qa.util.TextUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;

public class FlightAnalysisTests extends BaseTest {

    @Test(retryAnalyzer = RetryAnalyzer.class)
    public void case4_shouldExtractAnalyseAndPersistFlightResults() {
        SearchCriteria criteria = SearchCriteria.oneWay(
                ConfigManager.getString("case4.origin", "Istanbul"),
                ConfigManager.getString("case4.destination", "Lefkosa"),
                DateUtils.fromOffsetDays(ConfigManager.getInt("case4.departure.offset.days", 14))
        );

        FlightResultsPage resultsPage = homePage.open().search(criteria);
        List<FlightCard> cards = resultsPage.collectVisibleFlightCardsForAnalysis();
        Assert.assertFalse(cards.isEmpty(), "Case 4 must extract at least one flight result");

        // Basic integrity checks: Case 4 requirement says we should extract these fields for all flights.
        for (FlightCard card : cards) {
            Assert.assertNotNull(card.airline(), "Airline must be extracted for all flights");
            Assert.assertFalse(card.airline().isBlank(), "Airline must be extracted for all flights");
            Assert.assertNotNull(card.price(), "Price must be extracted/parsed for all flights");

            Assert.assertNotNull(card.departureTime(), "Departure time must be extracted for all flights");
            Assert.assertFalse(card.departureTime().isBlank(), "Departure time must be extracted for all flights");
            Assert.assertNotNull(card.arrivalTime(), "Arrival time must be extracted for all flights");
            Assert.assertFalse(card.arrivalTime().isBlank(), "Arrival time must be extracted for all flights");

            Assert.assertNotNull(card.duration(), "Flight duration must be extracted for all flights");
            Assert.assertFalse(card.duration().isBlank(), "Flight duration must be extracted for all flights");
            Assert.assertTrue(card.durationMinutes().isPresent(),
                    "Flight duration must be parseable (hours/minutes) for all flights");

            Assert.assertNotNull(card.connectionInfo(), "Connection info must be extracted for all flights");
            Assert.assertFalse(card.connectionInfo().isBlank(), "Connection info must be extracted for all flights");
        }

        String artifactPrefix = TextUtils.slugify(criteria.origin() + "-" + criteria.destination())
                + "-" + criteria.departureDate();
        Path csvPath = ArtifactPaths.analysis().resolve(artifactPrefix + "-results.csv");
        Path summaryPath = ArtifactPaths.analysis().resolve(artifactPrefix + "-airline-price-summary.txt");
        Path barChartPath = ArtifactPaths.analysis().resolve(artifactPrefix + "-airline-price-summary.png");
        Path heatMapPath = ArtifactPaths.analysis().resolve(artifactPrefix + "-price-heatmap.png");
        Path costEffectivePath = ArtifactPaths.analysis().resolve(artifactPrefix + "-cost-effective-flights.csv");

        CsvUtils.writeFlights(csvPath, cards);
        List<AirlinePriceStats> stats = FlightAnalysisService.calculateAirlineStats(cards);
        List<CostEffectiveFlight> costEffectiveFlights = FlightAnalysisService.findMostCostEffectiveFlights(
                cards,
                ConfigManager.getInt("case4.cost.effective.limit", 5)
        );

        Assert.assertFalse(stats.isEmpty(), "Case 4 must produce airline price stats");
        for (AirlinePriceStats stat : stats) {
            Assert.assertTrue(stat.flightCount() > 0, "Each airline stat must have a positive flight count");
            Assert.assertTrue(
                    stat.minPrice().compareTo(stat.averagePrice()) <= 0,
                    "Invariant: minPrice must be <= averagePrice for each airline"
            );
            Assert.assertTrue(
                    stat.averagePrice().compareTo(stat.maxPrice()) <= 0,
                    "Invariant: averagePrice must be <= maxPrice for each airline"
            );
        }

        int limit = ConfigManager.getInt("case4.cost.effective.limit", 5);
        long eligibleCount = cards.stream()
                .filter(card -> card.price() != null && card.price().compareTo(java.math.BigDecimal.ZERO) > 0)
                .filter(card -> card.durationMinutes().isPresent())
                .count();
        int expectedSize = (int) Math.min(Math.max(limit, 1), eligibleCount);
        Assert.assertEquals(costEffectiveFlights.size(), expectedSize,
                "Cost-effective flights list size must respect the configured limit and eligibility");

        // Ensure cost-effective flights are sorted by score ascending (with deterministic tie-breakers).
        for (int i = 1; i < costEffectiveFlights.size(); i++) {
            Assert.assertTrue(costEffectiveFlights.get(i - 1).score().compareTo(costEffectiveFlights.get(i).score()) <= 0,
                    "Cost-effective flights must be ordered by ascending score");
        }

        FlightAnalysisService.writeSummary(summaryPath, stats, cards, costEffectiveFlights);
        FlightAnalysisService.writeCostEffectiveFlights(costEffectivePath, costEffectiveFlights);
        ChartUtils.writeAirlineSummaryChart(barChartPath, stats);
        ChartUtils.writeHeatMap(heatMapPath, cards);

        Assert.assertTrue(Files.exists(csvPath), "CSV output must be created");
        Assert.assertTrue(Files.exists(summaryPath), "Summary output must be created");
        Assert.assertTrue(Files.exists(costEffectivePath), "Cost-effective flight output must be created");
        Assert.assertTrue(Files.exists(barChartPath), "Bar chart output must be created");
        Assert.assertTrue(Files.exists(heatMapPath), "Heat map output must be created");
    }
}
