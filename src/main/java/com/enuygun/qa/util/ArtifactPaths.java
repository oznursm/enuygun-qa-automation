package com.enuygun.qa.util;

import com.enuygun.qa.config.ConfigManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ArtifactPaths {

    private ArtifactPaths() {
    }

    public static Path root() {
        return ConfigManager.getPath("artifacts.dir", "build/artifacts");
    }

    public static Path reports() {
        return root().resolve("reports");
    }

    public static Path screenshots() {
        return root().resolve("screenshots");
    }

    public static Path logs() {
        return root().resolve("logs");
    }

    public static Path analysis() {
        return root().resolve("analysis");
    }

    public static Path reportFile() {
        return reports().resolve("index.html");
    }

    public static void ensureBaseStructure() {
        try {
            Files.createDirectories(reports());
            Files.createDirectories(screenshots());
            Files.createDirectories(logs());
            Files.createDirectories(analysis());
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to create artifact directories under " + root(), exception);
        }
    }
}

