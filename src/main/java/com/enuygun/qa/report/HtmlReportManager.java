package com.enuygun.qa.report;

import com.enuygun.qa.config.ConfigManager;
import com.enuygun.qa.util.ArtifactPaths;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class HtmlReportManager {

    private static final List<TestResultRecord> RESULTS = new ArrayList<>();

    private HtmlReportManager() {
    }

    public static synchronized void add(TestResultRecord record) {
        RESULTS.add(record);
    }

    public static synchronized void writeReport(String suiteName) {
        Path reportPath = ArtifactPaths.reportFile();
        String generatedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        long passed = RESULTS.stream().filter(result -> "PASSED".equals(result.status())).count();
        long failed = RESULTS.stream().filter(result -> "FAILED".equals(result.status())).count();
        long skipped = RESULTS.stream().filter(result -> "SKIPPED".equals(result.status())).count();

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\">")
                .append("<title>Enuygun QA Automation Report</title>")
                .append("<style>")
                .append("body{font-family:Segoe UI,Arial,sans-serif;margin:32px;background:#f5f7fa;color:#17202a;}")
                .append(".card{background:#fff;border-radius:12px;padding:24px;box-shadow:0 8px 24px rgba(0,0,0,.08);margin-bottom:24px;}")
                .append(".summary{display:flex;gap:16px;flex-wrap:wrap;}")
                .append(".pill{padding:12px 16px;border-radius:10px;background:#eef2f7;font-weight:600;}")
                .append("table{width:100%;border-collapse:collapse;}")
                .append("th,td{padding:12px;border-bottom:1px solid #e5e7eb;text-align:left;vertical-align:top;}")
                .append("th{background:#f8fafc;}")
                .append(".PASSED{color:#0f9d58;font-weight:700;}")
                .append(".FAILED{color:#d93025;font-weight:700;}")
                .append(".SKIPPED{color:#f39c12;font-weight:700;}")
                .append("a{color:#0b63ce;text-decoration:none;}")
                .append("pre{white-space:pre-wrap;margin:0;font-family:Consolas,monospace;font-size:12px;}")
                .append("</style></head><body>");

        html.append("<div class=\"card\">")
                .append("<h1>Enuygun QA Automation Report</h1>")
                .append("<p><strong>Suite:</strong> ").append(escape(suiteName)).append("</p>")
                .append("<p><strong>Generated:</strong> ").append(escape(generatedAt)).append("</p>")
                .append("<p><strong>Browser:</strong> ").append(escape(ConfigManager.getString("browser", "chrome"))).append("</p>")
                .append("<p><strong>Base URL:</strong> ").append(escape(ConfigManager.getString("base.url"))).append("</p>")
                .append("</div>");

        html.append("<div class=\"card summary\">")
                .append("<div class=\"pill\">Total: ").append(RESULTS.size()).append("</div>")
                .append("<div class=\"pill\">Passed: ").append(passed).append("</div>")
                .append("<div class=\"pill\">Failed: ").append(failed).append("</div>")
                .append("<div class=\"pill\">Skipped: ").append(skipped).append("</div>")
                .append("</div>");

        html.append("<div class=\"card\"><table><thead><tr>")
                .append("<th>Test</th><th>Status</th><th>Duration (ms)</th><th>Details</th><th>Screenshot</th>")
                .append("</tr></thead><tbody>");

        RESULTS.stream()
                .sorted(Comparator.comparing(TestResultRecord::className).thenComparing(TestResultRecord::testName))
                .forEach(result -> html.append("<tr>")
                        .append("<td><strong>").append(escape(result.className())).append("</strong><br>").append(escape(result.testName())).append("</td>")
                        .append("<td class=\"").append(result.status()).append("\">").append(result.status()).append("</td>")
                        .append("<td>").append(result.durationMillis()).append("</td>")
                        .append("<td><pre>").append(escape(result.details())).append("</pre></td>")
                        .append("<td>")
                        .append(result.screenshotRelativePath() == null || result.screenshotRelativePath().isBlank()
                                ? "-"
                                : "<a href=\"" + escape(result.screenshotRelativePath()) + "\">Open</a>")
                        .append("</td>")
                        .append("</tr>"));

        html.append("</tbody></table></div></body></html>");

        try {
            Files.writeString(reportPath, html, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write HTML report to " + reportPath, exception);
        }
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}

