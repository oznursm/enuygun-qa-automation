package com.enuygun.qa.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

public final class ScreenshotUtils {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private ScreenshotUtils() {
    }

    public static Path takeScreenshot(WebDriver driver, String testName) {
        if (!(driver instanceof TakesScreenshot takesScreenshot)) {
            return null;
        }

        ArtifactPaths.ensureBaseStructure();
        Path target = ArtifactPaths.screenshots().resolve(
                TextUtils.slugify(testName) + "_" + FORMATTER.format(LocalDateTime.now()) + ".png"
        );

        try {
            Path source = takesScreenshot.getScreenshotAs(OutputType.FILE).toPath();
            Files.copy(source, target);
            return target;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to store screenshot under " + target, exception);
        }
    }
}

