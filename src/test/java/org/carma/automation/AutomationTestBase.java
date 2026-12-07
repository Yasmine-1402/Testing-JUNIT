package org.carma.automation;

import java.time.Duration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.function.Executable;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

abstract class AutomationTestBase {
    @RegisterExtension
    protected static final AutomationReportExtension REPORT_EXTENSION = new AutomationReportExtension();

    private WebDriver driver;

    @BeforeEach
    void startBrowser(TestInfo testInfo) {
        ReportRecorder.begin(testInfo.getDisplayName());
        REPORT_EXTENSION.start(testInfo.getDisplayName());
        AutomationConfig.requireIsolatedBackend();
        AutomationConfig.baseUrl();

        ChromeOptions options = new ChromeOptions();
        if (AutomationConfig.headless()) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--disable-dev-shm-usage", "--no-sandbox", "--window-size=1440,1000");
        driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
    }

    @AfterEach
    void closeBrowser() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }

    @AfterAll
    static void publishLocalReport() {
        ReportRecorder.writeAndZip();
    }

    protected WebDriver driver() {
        return driver;
    }

    protected void step(String name, Executable action) throws Throwable {
        ReportRecorder.stepStarted(name);
        try {
            action.execute();
        } catch (Throwable failure) {
            String status = failure instanceof org.opentest4j.TestAbortedException ? "SKIPPED" : "FAILED";
            try {
                ReportRecorder.stepFinished(status, failure.getMessage(), driver);
            } catch (ReportRecorder.ScreenshotCaptureException captureFailure) {
                if (failure instanceof org.opentest4j.TestAbortedException) {
                    throw captureFailure;
                }
                failure.addSuppressed(captureFailure);
            }
            throw failure;
        }
        ReportRecorder.stepFinished(true, "", driver);
    }

    protected LoginPage loginPage() {
        return new LoginPage(driver);
    }

    protected void loginAs(String employeeIdFixture, String passwordFixture) {
        LoginPage page = loginPage();
        page.open();
        page.login(AutomationConfig.fixture(employeeIdFixture), AutomationConfig.fixture(passwordFixture));
    }
}
