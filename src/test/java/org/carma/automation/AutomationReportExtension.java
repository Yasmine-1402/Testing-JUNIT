package org.carma.automation;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;
import org.junit.jupiter.api.extension.TestWatcher;
import org.openqa.selenium.WebDriver;

final class AutomationReportExtension implements TestWatcher, TestExecutionExceptionHandler {
    private final Map<String, Instant> startedAt = new ConcurrentHashMap<>();

    @Override
    public void handleTestExecutionException(ExtensionContext context, Throwable throwable)
            throws Throwable {
        Object instance = context.getRequiredTestInstance();
        if (!(throwable instanceof org.opentest4j.TestAbortedException)
                && !(throwable instanceof ReportRecorder.ScreenshotCaptureException)
                && instance instanceof AutomationTestBase test && test.driver() != null) {
            ReportRecorder.failureScreenshot(test.driver(), throwable);
        }
        throw throwable;
    }

    @Override
    public void testSuccessful(ExtensionContext context) {
        complete(context, "PASSED", null);
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        complete(context, "FAILED", cause);
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        complete(context, "SKIPPED", cause);
    }

    @Override
    public void testDisabled(ExtensionContext context, Optional<String> reason) {
        Throwable detail = reason.map(message -> (Throwable) new IllegalStateException(message))
                .orElse(null);
        ReportRecorder.finish(context.getDisplayName(), "SKIPPED", detail, 0);
    }

    private void complete(ExtensionContext context, String status, Throwable failure) {
        String key = context.getDisplayName();
        Instant start = startedAt.remove(key);
        long duration = start == null ? 0 : Duration.between(start, Instant.now()).toMillis();
        ReportRecorder.finish(context.getDisplayName(), status, failure, duration);
    }

    void start(String displayName) {
        startedAt.put(displayName, Instant.now());
    }
}
