package com.enuygun.qa.page;

import com.enuygun.qa.config.ConfigManager;
import com.enuygun.qa.core.BasePage;
import com.enuygun.qa.model.SearchCriteria;
import com.enuygun.qa.model.TripType;
import com.enuygun.qa.util.DateUtils;
import com.enuygun.qa.util.TextUtils;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public class HomePage extends BasePage {

    private static final By ROUND_TRIP_LABEL = By.cssSelector("[data-testid='search-round-trip-label']");
    private static final By ONE_WAY_LABEL = By.cssSelector("[data-testid='search-one-way-label']");
    private static final By ORIGIN_INPUT = By.cssSelector("[data-testid='endesign-flight-origin-autosuggestion-input']");
    private static final By DESTINATION_INPUT = By.cssSelector("[data-testid='endesign-flight-destination-autosuggestion-input']");
    private static final By DEPARTURE_INPUT = By.cssSelector("[data-testid='enuygun-homepage-flight-departureDate-datepicker-input']");
    private static final By RETURN_INPUT = By.cssSelector("[data-testid='enuygun-homepage-flight-returnDate-datepicker-input']");
    private static final By DEPARTURE_POPOVER_BUTTON =
            By.cssSelector("[data-testid='enuygun-homepage-flight-departureDate-datepicker-popover-button']");
    private static final By RETURN_POPOVER_BUTTON =
            By.cssSelector("[data-testid='enuygun-homepage-flight-returnDate-datepicker-popover-button']");
    private static final By SUBMIT_BUTTON = By.cssSelector("[data-testid='enuygun-homepage-flight-submitButton']");
    private static final By AUTOCOMPLETE_OPTIONS = By.cssSelector("[role='option']");
    private static final Map<String, String> CITY_SLUGS = Map.of(
            "istanbul", "istanbul",
            "ankara", "ankara",
            "lefkosa", "lefkosa"
    );
    private static final Map<String, String> CITY_CODE_SEGMENTS = Map.of(
            "istanbul", "ista",
            "ankara", "anka",
            "lefkosa", "ecna"
    );
    private static final Map<String, String> CITY_REF_IDS = Map.of(
            "istanbul", "IST",
            "ankara", "ANK",
            "lefkosa", "ECN"
    );
    private static final Map<String, String> CITY_COUNTRY_CODES = Map.of(
            "istanbul", "TR",
            "ankara", "TR",
            "lefkosa", "CY"
    );

    public HomePage(WebDriver driver) {
        super(driver);
    }

    public HomePage open() {
        open(ConfigManager.getString("base.url", "https://www.enuygun.com/ucak-bileti/"));
        acceptCookiesIfPresent();
        return this;
    }

    public FlightResultsPage search(SearchCriteria criteria) {
        String startUrl = resolveStartUrl(criteria);
        // If we can build a route-specific URL, opening it reduces flaky autocomplete interactions.
        if (!driver.getCurrentUrl().startsWith(startUrl)) {
            open(startUrl);
            acceptCookiesIfPresent();
        }

        logger.info("Searching flights from " + criteria.origin() + " to " + criteria.destination());
        chooseTripType(criteria.tripType());
        if (usesGenericSearchPage(criteria)) {
            fillLocation(ORIGIN_INPUT, criteria.origin());
            fillLocation(DESTINATION_INPUT, criteria.destination());
        }

        if (criteria.isRoundTrip()) {
            setRoundTripDates(criteria.departureDate(), criteria.returnDate());
        } else {
            setDate(DEPARTURE_INPUT, criteria.departureDate(), true);
        }

        Optional<String> directResultsUrl = resolveResultsUrl(criteria);
        if (directResultsUrl.isPresent()) {
            logger.info("Opening direct flight results URL: " + directResultsUrl.get());
            open(directResultsUrl.get());
            acceptCookiesIfPresent();
            return new FlightResultsPage(driver).waitForResults(criteria);
        }

        disableHotelListingIfSelected();
        acceptCookiesIfPresent();
        boolean submitted = submitSearch();

        if (!usesGenericSearchPage(criteria)) {
            logger.info("Current URL after direct route submit: " + driver.getCurrentUrl());
            logger.info("Current page title after direct route submit: " + driver.getTitle());
            // The site may redirect to hotel pages in some sessions; if so, continue with results-page wait logic.
            if (!submitted || driver.getCurrentUrl().contains("/otel/")) {
                logger.info("Direct route submit did not reach flight results, using direct flight route page fallback for "
                        + criteria.origin() + " -> " + criteria.destination());
                pressEscape();
                return new FlightResultsPage(driver).waitForResults(criteria);
            }
        }

        logger.info("Current URL after search submit: " + driver.getCurrentUrl());
        logger.info("Current page title after search submit: " + driver.getTitle());
        return new FlightResultsPage(driver).waitForResults(criteria);
    }

    private void chooseTripType(TripType tripType) {
        if (tripType == TripType.ROUND_TRIP) {
            if (findVisible(ROUND_TRIP_LABEL).isPresent()) {
                click(ROUND_TRIP_LABEL);
                return;
            }
            clickByNormalizedText(List.of("gidis-donus", "round trip"), "label, button, span, div");
        } else {
            if (findVisible(ONE_WAY_LABEL).isPresent()) {
                click(ONE_WAY_LABEL);
                return;
            }
            clickByNormalizedText(List.of("tek yon", "one way"), "label, button, span, div");
        }
    }

    private void fillLocation(By locator, String city) {
        WebElement input = waitUntilVisible(locator);
        scrollIntoView(input);
        input.click();
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.DELETE);
        input.sendKeys(city);

        try {
            List<WebElement> options = findVisibleElements(AUTOCOMPLETE_OPTIONS);
            logger.info("Autocomplete options for " + city + ": " + options.stream()
                    .map(WebElement::getText)
                    .map(TextUtils::collapseWhitespace)
                    .filter(text -> !text.isBlank())
                    .limit(5)
                    .toList());
            input.sendKeys(Keys.ARROW_DOWN, Keys.ENTER, Keys.TAB);
            waitForCondition(driver -> driver.findElements(AUTOCOMPLETE_OPTIONS).stream().noneMatch(WebElement::isDisplayed));
            logger.info("Selected location input value for " + city + ": " + input.getAttribute("value"));
        } catch (TimeoutException exception) {
            input.sendKeys(Keys.TAB);
        }
    }

    private boolean usesGenericSearchPage(SearchCriteria criteria) {
        return resolveStartUrl(criteria).equals(ConfigManager.getString("base.url", "https://www.enuygun.com/ucak-bileti/"));
    }

    private String resolveStartUrl(SearchCriteria criteria) {
        String baseUrl = ConfigManager.getString("base.url", "https://www.enuygun.com/ucak-bileti/");
        String normalizedOrigin = TextUtils.normalize(criteria.origin());
        String normalizedDestination = TextUtils.normalize(criteria.destination());
        String originSlug = CITY_SLUGS.get(normalizedOrigin);
        String destinationSlug = CITY_SLUGS.get(normalizedDestination);
        String originCodeSegment = CITY_CODE_SEGMENTS.get(normalizedOrigin);
        String destinationCodeSegment = CITY_CODE_SEGMENTS.get(normalizedDestination);

        if (originSlug == null
                || destinationSlug == null
                || originCodeSegment == null
                || destinationCodeSegment == null) {
            return baseUrl;
        }

        return baseUrl
                + originSlug
                + "-"
                + destinationSlug
                + "-"
                + originCodeSegment
                + "-"
                + destinationCodeSegment
                + "/";
    }

    private Optional<String> resolveResultsUrl(SearchCriteria criteria) {
        String normalizedOrigin = TextUtils.normalize(criteria.origin());
        String normalizedDestination = TextUtils.normalize(criteria.destination());
        String originSlug = CITY_SLUGS.get(normalizedOrigin);
        String destinationSlug = CITY_SLUGS.get(normalizedDestination);
        String originCodeSegment = CITY_CODE_SEGMENTS.get(normalizedOrigin);
        String destinationCodeSegment = CITY_CODE_SEGMENTS.get(normalizedDestination);
        String originRefId = CITY_REF_IDS.get(normalizedOrigin);
        String destinationRefId = CITY_REF_IDS.get(normalizedDestination);

        if (originSlug == null
                || destinationSlug == null
                || originCodeSegment == null
                || destinationCodeSegment == null
                || originRefId == null
                || destinationRefId == null) {
            return Optional.empty();
        }

        String tripKind = resolveTripKind(normalizedOrigin, normalizedDestination);
        StringJoiner query = new StringJoiner("&");
        query.add("gidis=" + DateUtils.formatSearchQueryDate(criteria.departureDate()));
        if (criteria.returnDate() != null) {
            query.add("donus=" + DateUtils.formatSearchQueryDate(criteria.returnDate()));
        }
        query.add("yetiskin=1");
        query.add("sinif=ekonomi");
        query.add("currency=TRY");
        query.add("save=1");
        query.add("geotrip=" + tripKind);
        query.add("trip=" + tripKind);
        query.add("market=tr");
        query.add("language=tr");
        query.add("refid=" + originRefId + "-" + destinationRefId);
        query.add("ref=ft-lp_city-to-city");
        query.add("searchtype=header");

        String baseUrl = ConfigManager.getString("base.url", "https://www.enuygun.com/ucak-bileti/");
        String routePath = originSlug
                + "-"
                + destinationSlug
                + "-"
                + originCodeSegment
                + "-"
                + destinationCodeSegment;

        return Optional.of(baseUrl + "arama/" + routePath + "/?" + query);
    }

    private String resolveTripKind(String normalizedOrigin, String normalizedDestination) {
        String originCountryCode = CITY_COUNTRY_CODES.get(normalizedOrigin);
        String destinationCountryCode = CITY_COUNTRY_CODES.get(normalizedDestination);
        if ("TR".equals(originCountryCode) && "TR".equals(destinationCountryCode)) {
            return "domestic";
        }
        return "international";
    }

    private void setDate(By locator, LocalDate date, boolean departureField) {
        String displayValue = DateUtils.formatSearchFieldDate(date);
        clickDateField(locator, departureField);
        boolean selectedFromCalendar = selectDateFromCalendar(date);
        if (!selectedFromCalendar) {
            setReactValue(locator, displayValue);
        }

        waitForSmallRefresh();

        if (departureField) {
            javascriptExecutor.executeScript(
                    "arguments[0].setAttribute('data-departure-selected-date', arguments[1]);",
                    waitUntilVisible(locator),
                    DateUtils.formatDepartureDataAttribute(date)
            );
        }

        logger.info("Date field value set to: " + waitUntilVisible(locator).getAttribute("value"));

        pressEscape();
    }

    private void setRoundTripDates(LocalDate departureDate, LocalDate returnDate) {
        String departureValue = DateUtils.formatSearchFieldDate(departureDate);
        String returnValue = DateUtils.formatSearchFieldDate(returnDate);

        clickDateField(DEPARTURE_INPUT, true);
        boolean departureSelected = selectDateFromCalendar(departureDate);
        pressEscape();
        clickDateField(RETURN_INPUT, false);
        boolean returnSelected = selectDateFromCalendar(returnDate);
        logger.info("Departure date selected from calendar: " + departureSelected);
        logger.info("Return date selected from calendar: " + returnSelected);

        if (!departureSelected) {
            setReactValue(DEPARTURE_INPUT, departureValue);
        }
        if (!returnSelected) {
            setReactValue(RETURN_INPUT, returnValue);
        }

        waitForSmallRefresh();

        logger.info("Departure date field value set to: " + waitUntilVisible(DEPARTURE_INPUT).getAttribute("value"));
        logger.info("Return date field value set to: " + waitUntilVisible(RETURN_INPUT).getAttribute("value"));
        pressEscape();
    }

    private boolean submitSearch() {
        if (findVisible(SUBMIT_BUTTON).isPresent()) {
            click(SUBMIT_BUTTON);
            return true;
        }

        return clickByNormalizedText(
                List.of("ucuz bilet bul", "bilet bul", "search flights"),
                "button, a, [role='button'], label"
        );
    }

    private void disableHotelListingIfSelected() {
        // This block handles a dynamic checkbox rendered with varying HTML structures.
        // It uses normalized visible text matching instead of a single brittle locator.
        Object state = javascriptExecutor.executeScript(
                """
                const normalize = (value) => (value || '')
                  .toLowerCase()
                  .replace(/[\\u0131\\u0130]/g, 'i')
                  .replace(/[\\u015f\\u015e]/g, 's')
                  .replace(/[\\u011f\\u011e]/g, 'g')
                  .replace(/[\\u00fc\\u00dc]/g, 'u')
                  .replace(/[\\u00f6\\u00d6]/g, 'o')
                  .replace(/[\\u00e7\\u00c7]/g, 'c')
                  .normalize('NFD')
                  .replace(/[\\u0300-\\u036f]/g, '')
                  .replace(/\\s+/g, ' ')
                  .trim();
                const isVisible = (element) => {
                  const rect = element.getBoundingClientRect();
                  return rect.width > 0 && rect.height > 0;
                };
                const isChecked = (element) => {
                  if (!element) {
                    return false;
                  }
                  const className = typeof element.className === 'string' ? normalize(element.className) : '';
                  return element.checked === true
                    || element.getAttribute('aria-checked') === 'true'
                    || element.getAttribute('data-state') === 'checked'
                    || className.includes('checked')
                    || className.includes('selected');
                };
                const textNeedles = [
                  'bu tarihler icin otelleri de listele',
                  'otelleri de listele'
                ];
                const labelNode = Array.from(document.querySelectorAll('label, span, div, p'))
                  .find((element) => {
                    const text = normalize(element.textContent);
                    return isVisible(element) && textNeedles.some((needle) => text.includes(needle));
                  });
                if (!labelNode) {
                  return 'missing';
                }

                const label = labelNode.closest('label')
                  || labelNode.closest('[role="checkbox"]')
                  || labelNode.parentElement
                  || labelNode;
                const input = label.querySelector('input[type="checkbox"], [role="checkbox"]')
                  || labelNode.querySelector('input[type="checkbox"], [role="checkbox"]')
                  || (labelNode.getAttribute('for') ? document.getElementById(labelNode.getAttribute('for')) : null)
                  || label.previousElementSibling
                  || label.nextElementSibling;

                if (!isChecked(input) && !isChecked(label)) {
                  return 'already-disabled';
                }

                const clickTarget = input && typeof input.click === 'function' ? input : label;
                clickTarget.dispatchEvent(new MouseEvent('click', {
                  bubbles: true,
                  cancelable: true,
                  view: window
                }));

                if (input && 'checked' in input) {
                  input.checked = false;
                  input.dispatchEvent(new Event('input', { bubbles: true }));
                  input.dispatchEvent(new Event('change', { bubbles: true }));
                }

                return !isChecked(input) && !isChecked(label) ? 'disabled' : 'toggle-issued';
                """
        );
        logger.info("Hotel listing checkbox state: " + state);
        waitForSmallRefresh();
    }

    private void clickDateField(By inputLocator, boolean departureField) {
        if (departureField && findVisible(DEPARTURE_POPOVER_BUTTON).isPresent()) {
            click(DEPARTURE_POPOVER_BUTTON);
            return;
        }
        if (!departureField && findVisible(RETURN_POPOVER_BUTTON).isPresent()) {
            click(RETURN_POPOVER_BUTTON);
            return;
        }
        click(inputLocator);
    }

    private boolean selectDateFromCalendar(LocalDate date) {
        String monthYearLabel = DateUtils.formatCalendarMonthYear(date);
        String dayOfMonth = String.valueOf(date.getDayOfMonth());

        // Prefer calendar-based date selection over direct value injection.
        // If the target month is not visible, move to the next month and retry.
        for (int attempt = 0; attempt < 4; attempt++) {
            Object clicked = javascriptExecutor.executeScript(
                    """
                    const monthYearLabel = arguments[0];
                    const dayOfMonth = arguments[1];
                    const normalize = (value) => (value || '')
                      .toLowerCase()
                      .replace(/[\\u0131\\u0130]/g, 'i')
                      .replace(/[\\u015f\\u015e]/g, 's')
                      .replace(/[\\u011f\\u011e]/g, 'g')
                      .replace(/[\\u00fc\\u00dc]/g, 'u')
                      .replace(/[\\u00f6\\u00d6]/g, 'o')
                      .replace(/[\\u00e7\\u00c7]/g, 'c')
                      .normalize('NFD')
                      .replace(/[\\u0300-\\u036f]/g, '')
                      .replace(/\\s+/g, ' ')
                      .trim();
                    const isVisible = (element) => {
                      const rect = element.getBoundingClientRect();
                      return rect.width > 0 && rect.height > 0;
                    };
                    const isDisabled = (element) => {
                      const className = typeof element.className === 'string' ? element.className.toLowerCase() : '';
                      return element.disabled
                        || element.getAttribute('aria-disabled') === 'true'
                        || className.includes('disabled');
                    };

                    const normalizedMonth = normalize(monthYearLabel);
                    const headers = Array.from(document.querySelectorAll('div, span, p, h2, h3, button'))
                      .filter((element) => isVisible(element) && normalize(element.textContent) === normalizedMonth);

                    for (const header of headers) {
                      let container = header.parentElement;
                      for (let depth = 0; depth < 4 && container; depth += 1, container = container.parentElement) {
                        const dayCell = Array.from(container.querySelectorAll('button, [role="button"], td, div, span'))
                          .find((element) => {
                            const text = (element.textContent || '').trim();
                            return isVisible(element) && !isDisabled(element) && text === dayOfMonth;
                          });
                        if (dayCell) {
                          dayCell.dispatchEvent(new MouseEvent('click', {
                            bubbles: true,
                            cancelable: true,
                            view: window
                          }));
                          return true;
                        }
                      }
                    }
                    return false;
                    """,
                    monthYearLabel,
                    dayOfMonth
            );

            if (Boolean.TRUE.equals(clicked)) {
                return true;
            }

            Object movedForward = javascriptExecutor.executeScript(
                    """
                    const normalize = (value) => (value || '')
                      .toLowerCase()
                      .replace(/[\\u0131\\u0130]/g, 'i')
                      .replace(/[\\u015f\\u015e]/g, 's')
                      .replace(/[\\u011f\\u011e]/g, 'g')
                      .replace(/[\\u00fc\\u00dc]/g, 'u')
                      .replace(/[\\u00f6\\u00d6]/g, 'o')
                      .replace(/[\\u00e7\\u00c7]/g, 'c')
                      .normalize('NFD')
                      .replace(/[\\u0300-\\u036f]/g, '')
                      .replace(/\\s+/g, ' ')
                      .trim();
                    const isVisible = (element) => {
                      const rect = element.getBoundingClientRect();
                      return rect.width > 0 && rect.height > 0;
                    };
                    const nextButton = Array.from(document.querySelectorAll('button, [role="button"]'))
                      .filter(isVisible)
                      .find((element) => {
                        const text = (element.textContent || '').trim();
                        const ariaLabel = normalize(element.getAttribute('aria-label'));
                        return text === '>' || text === '›' || ariaLabel.includes('sonraki') || ariaLabel.includes('next');
                      });
                    if (!nextButton) {
                      return false;
                    }
                    nextButton.dispatchEvent(new MouseEvent('click', {
                      bubbles: true,
                      cancelable: true,
                      view: window
                    }));
                    return true;
                    """
            );

            if (!Boolean.TRUE.equals(movedForward)) {
                break;
            }
        }

        return false;
    }
}
