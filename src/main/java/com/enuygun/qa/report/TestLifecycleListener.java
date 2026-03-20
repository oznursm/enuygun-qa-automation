package com.enuygun.qa.report;

import com.enuygun.qa.driver.DriverManager;
import com.enuygun.qa.util.ArtifactPaths;
import com.enuygun.qa.util.ScreenshotUtils;
import java.nio.file.Path;
import org.openqa.selenium.WebDriver;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

public class TestLifecycleListener implements ITestListener {

    @Override
    public void onTestSuccess(ITestResult result) {
        HtmlReportManager.add(toRecord(result, "PASSED", null));
    }

    @Override
    public void onTestFailure(ITestResult result) {
        WebDriver driver = DriverManager.getDriver();
        Path screenshot = driver == null ? null : ScreenshotUtils.takeScreenshot(driver, result.getName());
        String relativePath = screenshot == null
                ? null
                : ArtifactPaths.reports().relativize(screenshot).toString().replace("\\", "/");
        HtmlReportManager.add(toRecord(result, "FAILED", relativePath));
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        HtmlReportManager.add(toRecord(result, "SKIPPED", null));
    }

    @Override
    public void onFinish(ITestContext context) {
        HtmlReportManager.writeReport(context.getSuite().getName());
    }

    private TestResultRecord toRecord(ITestResult result, String status, String screenshotRelativePath) {
        String details = result.getThrowable() == null
                ? "Completed successfully."
                : result.getThrowable().getClass().getSimpleName() + ": " + result.getThrowable().getMessage();

        return new TestResultRecord(
                result.getTestClass().getName(),
                result.getMethod().getMethodName(),
                status,
                result.getEndMillis() - result.getStartMillis(),
                details,
                screenshotRelativePath
        );
    }
}
