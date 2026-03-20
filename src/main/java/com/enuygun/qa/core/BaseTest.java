package com.enuygun.qa.core;

import com.enuygun.qa.driver.DriverFactory;
import com.enuygun.qa.driver.DriverManager;
import com.enuygun.qa.page.HomePage;
import com.enuygun.qa.report.TestLifecycleListener;
import com.enuygun.qa.util.ArtifactPaths;
import com.enuygun.qa.util.LoggerUtils;
import java.util.logging.Logger;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;
import org.testng.annotations.Listeners;

@Listeners(TestLifecycleListener.class)
public abstract class BaseTest {

    protected Logger logger;
    protected WebDriver driver;
    protected HomePage homePage;

    @BeforeSuite(alwaysRun = true)
    public void beforeSuite() {
        ArtifactPaths.ensureBaseStructure();
        LoggerUtils.configure();
        logger = LoggerUtils.getLogger(getClass());
    }

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        driver = DriverFactory.createDriver();
        DriverManager.setDriver(driver);
        homePage = new HomePage(driver);
        logger = LoggerUtils.getLogger(getClass());
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
        DriverManager.clear();
    }
}

