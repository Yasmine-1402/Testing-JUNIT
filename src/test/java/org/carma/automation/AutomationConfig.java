package org.carma.automation;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Assumptions;

final class AutomationConfig {
    private static final Properties SETTINGS = load("automation.properties");
    private static final Properties FIXTURES = load("test-data.properties");

    private AutomationConfig() {}

    private static Properties load(String resource) {
        Properties properties = new Properties();
        try (InputStream stream = AutomationConfig.class.getClassLoader().getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalStateException("Missing test resource: " + resource);
            }
            properties.load(stream);
            return properties;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read " + resource, exception);
        }
    }

    static String setting(String key) {
        return SETTINGS.getProperty(key, "");
    }

    static String fixture(String key) {
        String envOverride = System.getenv("TEST_DATA_" + key.toUpperCase().replaceAll("[^A-Z0-9]", "_"));
        String value = envOverride == null ? FIXTURES.getProperty(key, "") : envOverride;
        if (value.startsWith("${") && value.endsWith("}")) {
            value = System.getenv(value.substring(2, value.length() - 1));
        }
        Assumptions.assumeTrue(value != null && !value.isBlank(),
                () -> "Required test fixture is not configured: " + key);
        return value;
    }

    static String baseUrl() {
        String value = System.getenv().getOrDefault("AUTOMATION_BASE_URL", setting("base.url"));
        URI uri = URI.create(value);
        Assumptions.assumeTrue("http".equalsIgnoreCase(uri.getScheme())
                        && ("localhost".equalsIgnoreCase(uri.getHost())
                        || "127.0.0.1".equals(uri.getHost())
                        || "::1".equals(uri.getHost())),
                "Only a loopback-hosted local test app is permitted.");
        return value.replaceAll("/+$", "");
    }

    static void requireIsolatedBackend() {
        String isolation = System.getenv("AUTOMATION_BACKEND_ISOLATED");
        String authEmulator = System.getenv("FIREBASE_AUTH_EMULATOR_HOST");
        String firestoreEmulator = System.getenv("FIRESTORE_EMULATOR_HOST");
        String expectedProject = System.getenv("AUTOMATION_FIREBASE_PROJECT_ID");
        String appProject = System.getenv("AUTOMATION_APP_FIREBASE_PROJECT_ID");
        Assumptions.assumeTrue("true".equalsIgnoreCase(isolation),
                "Set AUTOMATION_BACKEND_ISOLATED=true only after configuring an isolated app backend.");
        Assumptions.assumeTrue(isLoopbackHost(authEmulator) && isLoopbackHost(firestoreEmulator),
                "Both Firebase emulator hosts must resolve to loopback addresses.");
        Assumptions.assumeTrue(expectedProject != null && !expectedProject.isBlank()
                        && !"srd-system".equalsIgnoreCase(expectedProject)
                        && expectedProject.equals(appProject),
                "The isolated app Firebase project id must match AUTOMATION_FIREBASE_PROJECT_ID and must not be srd-system.");
        String sourceOverride = System.getenv("AUTOMATION_APP_SOURCE_FILE");
        Path firebaseConfig = sourceOverride == null || sourceOverride.isBlank()
                ? Paths.get("..", "Room-and-Lecture-Hall-Management-and-Booking-System-", "src", "firebase.js")
                : Paths.get(sourceOverride);
        Assumptions.assumeTrue(Files.isRegularFile(firebaseConfig),
                "AUTOMATION_APP_SOURCE_FILE must point to the isolated app's Firebase config.");
        try {
            String source = Files.readString(firebaseConfig);
            Matcher project = Pattern.compile("projectId\\s*:\\s*['\"]([^'\"]+)['\"]").matcher(source);
            boolean explicitIsolatedProject = project.find()
                    && expectedProject.equals(project.group(1))
                    && !"srd-system".equalsIgnoreCase(project.group(1));
            boolean emulatorConnectors = source.contains("connectAuthEmulator")
                    && source.contains("connectFirestoreEmulator");
            Assumptions.assumeTrue(explicitIsolatedProject && emulatorConnectors,
                    "The app's Firebase config must explicitly use the isolated project and connect both emulators.");
        } catch (IOException exception) {
            throw new IllegalStateException("Could not verify the app Firebase configuration", exception);
        }
    }

    private static boolean isLoopbackHost(String hostAndPort) {
        if (hostAndPort == null || hostAndPort.isBlank()) {
            return false;
        }
        String host = hostAndPort.trim().replaceAll("^\\[|\\]$", "");
        return host.startsWith("localhost:") || host.startsWith("127.0.0.1:")
                || host.startsWith("[::1]:") || host.startsWith("::1:");
    }

    static int timeoutSeconds() {
        return Integer.parseInt(setting("timeout.seconds"));
    }

    static boolean headless() {
        return Boolean.parseBoolean(setting("headless"));
    }
}
