package com.enuygun.qa.report;

public record TestResultRecord(
        String className,
        String testName,
        String status,
        long durationMillis,
        String details,
        String screenshotRelativePath
) {
}

