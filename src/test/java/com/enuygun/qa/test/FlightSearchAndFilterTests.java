package com.enuygun.qa.test;

import com.enuygun.qa.config.ConfigManager;
import com.enuygun.qa.core.BaseTest;
import com.enuygun.qa.model.FlightCard;
import com.enuygun.qa.model.SearchCriteria;
import com.enuygun.qa.model.TimeRange;
import com.enuygun.qa.page.FlightResultsPage;
import com.enuygun.qa.util.DateUtils;
import com.enuygun.qa.util.RetryAnalyzer;
import java.time.LocalTime;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;

public class FlightSearchAndFilterTests extends BaseTest {

    @Test(retryAnalyzer = RetryAnalyzer.class)
    public void case1_shouldFilterRoundTripFlightsByDepartureWindow() {
        TimeRange timeRange = new TimeRange(LocalTime.of(10, 0), LocalTime.of(18, 0));
        SearchCriteria criteria = SearchCriteria.roundTrip(
                ConfigManager.getString("case1.origin", "Istanbul"),
                ConfigManager.getString("case1.destination", "Ankara"),
                DateUtils.fromOffsetDays(ConfigManager.getInt("departure.offset.days", 10)),
                DateUtils.fromOffsetDays(ConfigManager.getInt("return.offset.days", 17))
        ).withDepartureTimeRange(timeRange);

        FlightResultsPage resultsPage = homePage.open().search(criteria);
        Assert.assertTrue(resultsPage.routeMatches(criteria), "Search results must match the selected route");

        resultsPage.applyDepartureTimeFilter(timeRange);
        List<FlightCard> cards = resultsPage.collectVisibleFlightCards();

        Assert.assertFalse(cards.isEmpty(), "Case 1 must display flight cards after filtering");
        Assert.assertTrue(
                cards.stream().allMatch(card -> card.matchesRoute(criteria.origin(), criteria.destination())),
                "All displayed flights must match the selected route"
        );
        Assert.assertTrue(resultsPage.allFlightsWithin(timeRange, cards),
                "All displayed flights must be within the selected departure time range");
    }

    @Test(retryAnalyzer = RetryAnalyzer.class)
    public void case2_shouldSortTurkishAirlinesFlightsByAscendingPrice() {
        TimeRange timeRange = new TimeRange(LocalTime.of(10, 0), LocalTime.of(18, 0));
        SearchCriteria criteria = SearchCriteria.roundTrip(
                ConfigManager.getString("case2.origin", "Istanbul"),
                ConfigManager.getString("case2.destination", "Ankara"),
                DateUtils.fromOffsetDays(ConfigManager.getInt("departure.offset.days", 10)),
                DateUtils.fromOffsetDays(ConfigManager.getInt("return.offset.days", 17))
        ).withDepartureTimeRange(timeRange).withAirline(ConfigManager.getString("case2.airline", "Turk Hava Yollari"));

        FlightResultsPage resultsPage = homePage.open().search(criteria);
        resultsPage.applyDepartureTimeFilter(timeRange)
                .filterByAirline(criteria.airline())
                .sortByPriceAscending();

        List<FlightCard> cards = resultsPage.collectVisibleFlightCards();

        Assert.assertFalse(cards.isEmpty(), "Case 2 must display filtered flight cards");
        Assert.assertTrue(
                cards.stream().allMatch(card -> card.matchesRoute(criteria.origin(), criteria.destination())),
                "All displayed flights must match the selected route"
        );
        Assert.assertTrue(resultsPage.allFlightsMatchAirline(criteria.airline(), cards),
                "All displayed flights must belong to the selected airline");
        Assert.assertTrue(resultsPage.pricesAreAscending(cards),
                "Displayed prices must be in ascending order");
    }
}

