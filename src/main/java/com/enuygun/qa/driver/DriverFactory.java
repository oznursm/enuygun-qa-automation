package com.enuygun.qa.driver;

import com.enuygun.qa.config.ConfigManager;
import com.enuygun.qa.util.LoggerUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.logging.Logger;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.firefox.GeckoDriverService;

public final class DriverFactory {

    private static final Logger LOGGER = LoggerUtils.getLogger(DriverFactory.class);

    private DriverFactory() {
    }

    public static WebDriver createDriver() {
        BrowserType browserType = BrowserType.from(ConfigManager.getString("browser", "chrome"));
        return switch (browserType) {
            case CHROME -> createChromeDriver();
            case FIREFOX -> createFirefoxDriver();
        };
    }

    private static WebDriver createChromeDriver() {
        ChromeOptions options = new ChromeOptions();
        options.setPageLoadStrategy(PageLoadStrategy.NORMAL);
        options.addArguments("--disable-notifications");
        options.addArguments("--disable-infobars");
        options.addArguments("--lang=tr-TR");
        options.addArguments("--window-size="
                + ConfigManager.getInt("window.width", 1600)
                + ","
                + ConfigManager.getInt("window.height", 1200));

        if (ConfigManager.getBoolean("headless", false)) {
            options.addArguments("--headless=new");
        }

        Path chromeBinary = Path.of(ConfigManager.getString(
                "chrome.binary",
                "C:/Program Files/Google/Chrome/Application/chrome.exe"
        ));
        if (Files.exists(chromeBinary)) {
            options.setBinary(chromeBinary.toFile());
        }

        Path chromeDriverPath = configuredExecutable("chrome.driver.path");
        WebDriver driver = chromeDriverPath == null
                ? new ChromeDriver(options)
                : new ChromeDriver(new ChromeDriverService.Builder()
                .usingDriverExecutable(chromeDriverPath.toFile())
                .build(), options);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(0));
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(ConfigManager.getInt("page.load.timeout.seconds", 60)));
        return driver;
    }

    private static WebDriver createFirefoxDriver() {
        FirefoxOptions options = new FirefoxOptions();
        options.setPageLoadStrategy(PageLoadStrategy.NORMAL);
        options.addArguments("--width=" + ConfigManager.getInt("window.width", 1600));
        options.addArguments("--height=" + ConfigManager.getInt("window.height", 1200));

        if (ConfigManager.getBoolean("headless", false)) {
            options.addArguments("-headless");
        }

        String firefoxBinary = ConfigManager.getString("firefox.binary", "");
        if (!firefoxBinary.isBlank()) {
            Path path = Path.of(firefoxBinary);
            if (Files.exists(path)) {
                options.setBinary(path);
            }
        }

        LOGGER.info("Creating Firefox driver");
        Path geckoDriverPath = configuredExecutable("gecko.driver.path");
        WebDriver driver = geckoDriverPath == null
                ? new FirefoxDriver(options)
                : new FirefoxDriver(new GeckoDriverService.Builder()
                .usingDriverExecutable(geckoDriverPath.toFile())
                .build(), options);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(0));
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(ConfigManager.getInt("page.load.timeout.seconds", 60)));
        return driver;
    }

    private static Path configuredExecutable(String configKey) {
        String executable = ConfigManager.getString(configKey, "");
        if (executable.isBlank()) {
            return null;
        }

        Path path = Path.of(executable);
        if (Files.exists(path)) {
            LOGGER.info("Using configured driver executable from " + path);
            return path;
        }

        LOGGER.warning("Configured driver executable was not found: " + path);
        return null;
    }
}
