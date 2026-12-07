package org.carma.automation;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

final class ReportRecorder {
    private static final Path REPORT_DIR = Paths.get(
            System.getProperty("junit.report.directory", "target/junit-report")).toAbsolutePath();
    private static final Map<String, TestRecord> TESTS = new ConcurrentHashMap<>();
    private static final ThreadLocal<TestRecord> CURRENT = new ThreadLocal<>();

    private ReportRecorder() {}

    static void begin(String displayName) {
        TestRecord record = new TestRecord(displayName);
        TESTS.put(displayName, record);
        CURRENT.set(record);
    }

    static void stepStarted(String name) {
        TestRecord record = currentRecord();
        record.steps.add(new StepRecord(name, Instant.now()));
    }

    static void stepFinished(boolean passed, String details, WebDriver driver) {
        stepFinished(passed ? "PASSED" : "FAILED", details, driver);
    }

    static void stepFinished(String status, String details, WebDriver driver) {
        TestRecord record = currentRecord();
        StepRecord step = record.steps.get(record.steps.size() - 1);
        step.status = status;
        step.durationMs = Duration.between(step.startedAt, Instant.now()).toMillis();
        step.details = details == null ? "" : details;
        try {
            step.screenshot = capture(driver, screenshotName(record, "step-" + record.steps.size()));
        } catch (ScreenshotCaptureException failure) {
            step.status = "FAILED";
            step.details = append(step.details, failure.getMessage());
            throw failure;
        }
    }

    static void failureScreenshot(WebDriver driver, Throwable failure) {
        TestRecord record = currentRecordOrNull();
        if (record != null) {
            record.failure = safeMessage(failure);
            try {
                record.failureScreenshot = capture(driver, screenshotName(record, "failure"));
            } catch (ScreenshotCaptureException captureFailure) {
                record.failureScreenshotFailure = captureFailure.getMessage();
            }
        }
    }

    static void finish(String displayName, String status, Throwable failure, long durationMs) {
        TestRecord record = TESTS.computeIfAbsent(displayName, TestRecord::new);
        record.status = status;
        record.durationMs = durationMs;
        if (failure != null && (record.failure == null || record.failure.isBlank())) {
            record.failure = safeMessage(failure);
        }
        if (CURRENT.get() == record) {
            CURRENT.remove();
        }
    }

    private static TestRecord currentRecord() {
        TestRecord record = currentRecordOrNull();
        if (record == null) {
            throw new IllegalStateException("No active test report record");
        }
        return record;
    }

    private static TestRecord currentRecordOrNull() {
        return CURRENT.get();
    }

    private static String screenshotName(TestRecord record, String suffix) {
        String base = record.caseId() + "-" + suffix;
        return base.replaceAll("[^A-Za-z0-9_-]", "_") + ".png";
    }

    private static String capture(WebDriver driver, String filename) {
        if (!(driver instanceof TakesScreenshot)) {
            throw new ScreenshotCaptureException("Screenshot capture failed: WebDriver does not support screenshots.");
        }
        try {
            Path screenshots = REPORT_DIR.resolve("screenshots");
            Files.createDirectories(screenshots);
            Path target = screenshots.resolve(filename);
            byte[] image = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Files.write(target, image);
            return "screenshots/" + filename;
        } catch (Exception exception) {
            throw new ScreenshotCaptureException(
                    "Screenshot capture/write failed for " + filename + ": " + safeMessage(exception), exception);
        }
    }

    static void writeAndZip() {
        try {
            Files.createDirectories(REPORT_DIR);
            Files.writeString(REPORT_DIR.resolve("index.html"), renderHtml(),
                    StandardCharsets.UTF_8);
            Path zipPath = REPORT_DIR.getParent().resolve("junit-report.zip");
            zipDirectory(REPORT_DIR, zipPath);
            System.out.println("JUnit HTML report: " + REPORT_DIR.resolve("index.html"));
            System.out.println("JUnit report archive: " + zipPath);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write or zip the JUnit report", exception);
        }
    }

    private static String renderHtml() {
        List<TestRecord> tests = new ArrayList<>(TESTS.values());
        tests.sort(Comparator.comparing(record -> record.caseId()));
        long passed = tests.stream().filter(test -> "PASSED".equals(test.status)).count();
        long failed = tests.stream().filter(test -> "FAILED".equals(test.status)).count();
        long skipped = tests.stream().filter(test -> "SKIPPED".equals(test.status)).count();
        StringBuilder html = new StringBuilder("""
                <!doctype html>
                <html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width">
                <title>Room Booking JUnit 5 Report</title>
                <style>
                body{font:15px/1.5 system-ui,sans-serif;max-width:1100px;margin:2rem auto;padding:0 1rem;color:#172033}
                h1{margin-bottom:.25rem}.summary{color:#475569;margin-bottom:1.5rem}
                article{border:1px solid #cbd5e1;border-radius:8px;margin:1rem 0;padding:1rem}
                .PASSED{color:#166534}.FAILED{color:#b91c1c}.SKIPPED{color:#92400e}
                li{margin:.65rem 0}img{display:block;max-width:min(100%,800px);border:1px solid #cbd5e1;margin-top:.5rem}
                code{white-space:pre-wrap;overflow-wrap:anywhere}
                </style></head><body><h1>Room Booking UI Automation</h1>
                """);
        html.append("<p class=\"summary\">Total: ").append(tests.size()).append(" · Passed: ")
                .append(passed).append(" · Failed: ").append(failed).append(" · Skipped: ")
                .append(skipped).append("</p>");
        for (TestRecord test : tests) {
            html.append("<article><h2>").append(escape(test.displayName)).append("</h2><strong class=\"")
                    .append(escape(test.status)).append("\">").append(escape(test.status))
                    .append("</strong> · ").append(test.durationMs).append(" ms");
            if (test.failure != null && !test.failure.isBlank()) {
                html.append("<p><code>").append(escape(test.failure)).append("</code></p>");
            }
            if (test.failureScreenshotFailure != null && !test.failureScreenshotFailure.isBlank()) {
                html.append("<p class=\"FAILED\">Failure screenshot error: ")
                        .append(escape(test.failureScreenshotFailure)).append("</p>");
            }
            html.append("<ol>");
            for (StepRecord step : test.steps) {
                html.append("<li><strong class=\"").append(escape(step.status)).append("\">")
                        .append(escape(step.status)).append("</strong> — ")
                        .append(escape(step.name)).append(" · ").append(step.durationMs).append(" ms");
                if (!step.details.isBlank()) {
                    html.append("<div>").append(escape(step.details)).append("</div>");
                }
                appendImage(html, step.screenshot);
                html.append("</li>");
            }
            if (test.failureScreenshot != null && !test.failureScreenshot.isBlank()) {
                html.append("<p>Failure screenshot</p>");
                appendImage(html, test.failureScreenshot);
            }
            html.append("</ol></article>");
        }
        return html.append("</body></html>").toString();
    }

    private static void appendImage(StringBuilder html, String path) {
        if (path != null && !path.isBlank()) {
            html.append("<img alt=\"Step screenshot\" src=\"").append(escape(path)).append("\">");
        }
    }

    private static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String safeMessage(Throwable failure) {
        if (failure == null) {
            return "";
        }
        String message = failure.getMessage();
        return failure.getClass().getSimpleName() + (message == null ? "" : ": " + message);
    }

    private static String append(String existing, String addition) {
        return existing == null || existing.isBlank() ? addition : existing + " — " + addition;
    }

    private static void zipDirectory(Path directory, Path zipPath) throws IOException {
        Files.createDirectories(zipPath.getParent());
        try (OutputStream output = Files.newOutputStream(zipPath);
             ZipOutputStream zip = new ZipOutputStream(output)) {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.filter(Files::isRegularFile).sorted().toList()) {
                    String entryName = directory.getFileName() + "/"
                            + directory.relativize(path).toString().replace('\\', '/');
                    zip.putNextEntry(new ZipEntry(entryName));
                    Files.copy(path, zip);
                    zip.closeEntry();
                }
            }
        }
    }

    private static final class TestRecord {
        private final String displayName;
        private final List<StepRecord> steps = new ArrayList<>();
        private String status = "SKIPPED";
        private String failure = "";
        private String failureScreenshot = "";
        private String failureScreenshotFailure = "";
        private long durationMs;

        private TestRecord(String displayName) {
            this.displayName = displayName;
        }

        private String caseId() {
            java.util.regex.Matcher matcher = java.util.regex.Pattern
                    .compile("(JUT-\\d{3})").matcher(displayName);
            return matcher.find() ? matcher.group(1) : displayName;
        }
    }

    private static final class StepRecord {
        private final String name;
        private final Instant startedAt;
        private String status = "RUNNING";
        private String details = "";
        private String screenshot = "";
        private long durationMs;

        private StepRecord(String name, Instant startedAt) {
            this.name = name;
            this.startedAt = startedAt;
        }
    }

    static final class ScreenshotCaptureException extends RuntimeException {
        ScreenshotCaptureException(String message) {
            super(message);
        }

        ScreenshotCaptureException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
