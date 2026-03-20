package com.enuygun.qa.core;

import com.enuygun.qa.config.ConfigManager;
import com.enuygun.qa.util.LoggerUtils;
import com.enuygun.qa.util.TextUtils;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;
import org.openqa.selenium.support.ui.WebDriverWait;

public abstract class BasePage {

    protected static final By BODY = By.tagName("body");

    protected final WebDriver driver;
    protected final WebDriverWait wait;
    protected final JavascriptExecutor javascriptExecutor;
    protected final Logger logger;

    protected BasePage(WebDriver driver) {
        this.driver = Objects.requireNonNull(driver, "driver must not be null");
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(ConfigManager.getInt("explicit.wait.seconds", 25)));
        this.javascriptExecutor = (JavascriptExecutor) driver;
        this.logger = LoggerUtils.getLogger(getClass());
    }

    protected void open(String url) {
        driver.get(url);
        waitForDocumentReady();
    }

    protected void waitForDocumentReady() {
        wait.until(webDriver -> "complete".equals(javascriptExecutor.executeScript("return document.readyState")));
    }

    protected WebElement waitUntilVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected Optional<WebElement> findVisible(By locator) {
        try {
            return Optional.of(waitUntilVisible(locator));
        } catch (TimeoutException exception) {
            return Optional.empty();
        }
    }

    protected List<WebElement> findVisibleElements(By locator) {
        return wait.until(driver -> {
            List<WebElement> visibleElements = new ArrayList<>();
            for (WebElement element : driver.findElements(locator)) {
                if (element.isDisplayed()) {
                    visibleElements.add(element);
                }
            }
            return visibleElements.isEmpty() ? null : visibleElements;
        });
    }

    protected void click(By locator) {
        WebElement element = wait.until(ExpectedConditions.elementToBeClickable(locator));
        scrollIntoView(element);
        element.click();
    }

    protected void type(By locator, String value) {
        WebElement element = waitUntilVisible(locator);
        scrollIntoView(element);
        element.click();
        element.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.DELETE);
        element.sendKeys(value);
    }

    protected void pressEscape() {
        new Actions(driver).sendKeys(Keys.ESCAPE).perform();
    }

    protected void scrollIntoView(WebElement element) {
        javascriptExecutor.executeScript(
                "arguments[0].scrollIntoView({block:'center', inline:'center', behavior:'instant'});",
                element
        );
    }

    protected boolean pageContainsText(String value) {
        String bodyText = TextUtils.collapseWhitespace(driver.findElement(BODY).getText());
        return TextUtils.containsNormalized(bodyText, value);
    }

    protected boolean clickByNormalizedText(Collection<String> candidates, String cssSelector) {
        // TR: Dinamik UI için genel click helper; text normalize edip görünür elemanı bulur.
        // EN: Generic click helper for dynamic UI; finds visible elements via normalized text.
        for (String candidate : candidates) {
            Object result = javascriptExecutor.executeScript(
                    """
                    const candidate = arguments[0];
                    const selector = arguments[1];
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
                    const nodes = Array.from(document.querySelectorAll(selector));
                    const normalizedCandidate = normalize(candidate);
                    const score = (node) => {
                      const tagName = (node.tagName || '').toLowerCase();
                      const role = normalize(node.getAttribute('role'));
                      const text = normalize(node.innerText || node.textContent || node.value || '');
                      const interactiveScore =
                        tagName === 'button' || tagName === 'a' || tagName === 'input' || tagName === 'label' ? 0 :
                        role === 'button' || role === 'tab' || role === 'checkbox' || role === 'link' ? 1 :
                        node.hasAttribute('onclick') || node.hasAttribute('href') || node.hasAttribute('for') ? 2 : 3;
                      const textScore =
                        text === normalizedCandidate ? 0 :
                        text.startsWith(normalizedCandidate) ? 1 :
                        text.includes(normalizedCandidate) ? 2 : 99;
                      return [interactiveScore, textScore, text.length];
                    };
                    const match = nodes
                      .filter((node) => {
                        const text = normalize(node.innerText || node.textContent || node.value || '');
                        return isVisible(node) && text.includes(normalizedCandidate);
                      })
                      .sort((left, right) => {
                        const leftScore = score(left);
                        const rightScore = score(right);
                        for (let index = 0; index < leftScore.length; index += 1) {
                          if (leftScore[index] !== rightScore[index]) {
                            return leftScore[index] - rightScore[index];
                          }
                        }
                        return 0;
                      })[0];
                    if (!match) {
                      return false;
                    }
                    match.scrollIntoView({ block: 'center', inline: 'center', behavior: 'instant' });
                    if (typeof match.click === 'function') {
                      match.click();
                    } else {
                      match.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true, view: window }));
                    }
                    return true;
                    """,
                    candidate,
                    cssSelector
            );

            if (Boolean.TRUE.equals(result)) {
                return true;
            }
        }
        return false;
    }

    protected void setReactValue(By locator, String value) {
        WebElement input = waitUntilVisible(locator);
        scrollIntoView(input);
        // TR: React input'lar düz setAttribute'ı bazen yok sayar.
        // EN: React-controlled inputs may ignore plain attribute updates.
        // TR: O yüzden native setter + input/change/blur event'leri tetikliyoruz.
        // EN: So we trigger native setter + input/change/blur events to sync state.
        javascriptExecutor.executeScript(
                """
                const input = arguments[0];
                const value = arguments[1];
                const previousValue = input.value;
                input.removeAttribute('readonly');
                const prototype = Object.getPrototypeOf(input);
                const descriptor = Object.getOwnPropertyDescriptor(prototype, 'value')
                  || Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');
                const setter = descriptor && descriptor.set;
                setter.call(input, value);
                if (input._valueTracker) {
                  input._valueTracker.setValue(previousValue);
                }
                input.dispatchEvent(new Event('input', { bubbles: true }));
                input.dispatchEvent(new Event('change', { bubbles: true }));
                input.dispatchEvent(new Event('blur', { bubbles: true }));
                """,
                input,
                value
        );
    }

    protected void waitForCondition(ExpectedCondition<?> condition) {
        wait.until(condition);
    }

    protected void waitForSmallRefresh() {
        new FluentWait<>(driver)
                .withTimeout(Duration.ofSeconds(10))
                .pollingEvery(Duration.ofMillis(200))
                .ignoring(NoSuchElementException.class)
                .ignoring(StaleElementReferenceException.class)
                .until(webDriver -> "complete".equals(javascriptExecutor.executeScript("return document.readyState")));
    }

    protected void acceptCookiesIfPresent() {
        clickByNormalizedText(
                List.of(
                        "tumunu kabul et",
                        "tumunu kabul",
                        "kabul et",
                        "accept all",
                        "accept"
                ),
                "button, [role='button'], a, label"
        );
    }
}
