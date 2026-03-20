package com.enuygun.qa.driver;

public enum BrowserType {
    CHROME,
    FIREFOX;

    public static BrowserType from(String value) {
        if (value == null || value.isBlank()) {
            return CHROME;
        }

        String normalized = value.trim().toUpperCase();
        for (BrowserType browserType : values()) {
            if (browserType.name().equals(normalized)) {
                return browserType;
            }
        }

        throw new IllegalArgumentException("Unsupported browser type: " + value);
    }
}

