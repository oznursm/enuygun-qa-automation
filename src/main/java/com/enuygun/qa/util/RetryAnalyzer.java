package com.enuygun.qa.util;

import com.enuygun.qa.config.ConfigManager;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

public class RetryAnalyzer implements IRetryAnalyzer {

    private final int maxRetryCount = ConfigManager.getInt("retry.count", 0);
    private int currentRetryCount;

    @Override
    public boolean retry(ITestResult result) {
        if (currentRetryCount < maxRetryCount) {
            currentRetryCount++;
            return true;
        }
        return false;
    }
}
