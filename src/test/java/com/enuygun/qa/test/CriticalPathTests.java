package com.enuygun.qa.test;

import com.enuygun.qa.config.ConfigManager;
import com.enuygun.qa.core.BaseTest;
import com.enuygun.qa.model.FlightCard;
import com.enuygun.qa.model.SearchCriteria;
import com.enuygun.qa.page.FlightResultsPage;
import com.enuygun.qa.util.ArtifactPaths;
import com.enuygun.qa.util.DateUtils;
import com.enuygun.qa.util.RetryAnalyzer;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;

public class CriticalPathTests extends BaseTest {

    @Test(retryAnalyzer = RetryAnalyzer.class)
    public void case3_shouldDocumentCriticalSearchJourney() throws IOException {
        SearchCriteria criteria = SearchCriteria.roundTrip(
                ConfigManager.getString("case1.origin", "Istanbul"),
                ConfigManager.getString("case1.destination", "Ankara"),
                DateUtils.fromOffsetDays(ConfigManager.getInt("departure.offset.days", 10)),
                DateUtils.fromOffsetDays(ConfigManager.getInt("return.offset.days", 17))
        );

        FlightResultsPage resultsPage = homePage.open().search(criteria);
        List<FlightCard> cards = resultsPage.collectVisibleFlightCards();

        Assert.assertTrue(resultsPage.routeMatches(criteria), "Critical path must end on the correct route page");
        Assert.assertFalse(cards.isEmpty(), "Critical path must produce visible flight results");

        Path criticalPathFile = ArtifactPaths.analysis().resolve("critical-path.md");
        String content = """
                # Critical Path

                1. Open ENUYGUN flight search homepage.
                2. Select round-trip mode.
                3. Enter origin city: %s
                4. Enter destination city: %s
                5. Set parameterized departure date: %s
                6. Set parameterized return date: %s
                7. Submit the search form.
                8. Validate that the results page matches the selected route.
                9. Validate that at least one flight card is visible.
                """.formatted(
                criteria.origin(),
                criteria.destination(),
                criteria.departureDate(),
                criteria.returnDate()
        );

        Files.writeString(criticalPathFile, content, StandardCharsets.UTF_8);
        Assert.assertTrue(Files.exists(criticalPathFile), "Critical path documentation must be created");
    }
}

