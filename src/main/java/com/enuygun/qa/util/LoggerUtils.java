package com.enuygun.qa.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public final class LoggerUtils {

    private static volatile boolean configured;

    private LoggerUtils() {
    }

    public static synchronized void configure() {
        if (configured) {
            return;
        }

        ArtifactPaths.ensureBaseStructure();
        Logger rootLogger = Logger.getLogger("");
        for (Handler handler : rootLogger.getHandlers()) {
            rootLogger.removeHandler(handler);
        }

        Formatter formatter = new Formatter() {
            @Override
            public String format(LogRecord record) {
                return "%s [%s] %s - %s%n".formatted(
                        java.time.LocalDateTime.now(),
                        record.getLevel().getName(),
                        record.getLoggerName(),
                        formatMessage(record)
                );
            }
        };

        ConsoleHandler consoleHandler = new ConsoleHandler();
        consoleHandler.setLevel(Level.INFO);
        consoleHandler.setFormatter(formatter);
        rootLogger.addHandler(consoleHandler);

        try {
            FileHandler fileHandler = new FileHandler(ArtifactPaths.logs().resolve("automation.log").toString(), true);
            fileHandler.setEncoding(StandardCharsets.UTF_8.name());
            fileHandler.setLevel(Level.ALL);
            fileHandler.setFormatter(formatter);
            rootLogger.addHandler(fileHandler);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to initialise file logger", exception);
        }

        rootLogger.setLevel(Level.INFO);
        configured = true;
    }

    public static Logger getLogger(Class<?> clazz) {
        configure();
        return Logger.getLogger(clazz.getName());
    }
}

