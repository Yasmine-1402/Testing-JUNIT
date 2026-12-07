package org.carma.automation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

final class FirestoreEmulatorReader {
    private static final String DATABASE_ID = "default";
    private final String baseUrl;
    private final String projectId;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    FirestoreEmulatorReader() {
        AutomationConfig.requireIsolatedBackend();
        String emulator = System.getenv("FIRESTORE_EMULATOR_HOST");
        this.baseUrl = "http://" + emulator;
        this.projectId = System.getenv("AUTOMATION_FIREBASE_PROJECT_ID");
    }

    JsonNode readDocument(String collection, String documentId) {
        URI uri = URI.create(documentPath(collection, documentId));
        HttpResponse<String> response = send(uri);
        if (response.statusCode() == 404) {
            return null;
        }
        return parseSuccess(response, uri);
    }

    List<JsonNode> readCollection(String collection) {
        List<JsonNode> documents = new ArrayList<>();
        String pageToken = "";
        do {
            String url = collectionPath(collection) + "?pageSize=1000";
            if (!pageToken.isBlank()) {
                url += "&pageToken=" + encode(pageToken);
            }
            URI uri = URI.create(url);
            HttpResponse<String> response = send(uri);
            JsonNode root = parseSuccess(response, uri);
            JsonNode items = root.path("documents");
            if (items.isArray()) {
                items.forEach(documents::add);
            }
            pageToken = root.path("nextPageToken").asText("");
        } while (!pageToken.isBlank());
        return documents;
    }

    JsonNode findByField(String collection, String fieldName, String expectedValue) {
        return readCollection(collection).stream()
                .filter(document -> expectedValue.equals(stringField(document, fieldName)))
                .findFirst().orElse(null);
    }

    JsonNode findAuditEntry(String actionType, String detailsFragment) {
        return readCollection("audit_logs").stream()
                .filter(document -> actionType.equals(stringField(document, "actionType")))
                .filter(document -> {
                    String details = stringField(document, "details");
                    return details != null && details.contains(detailsFragment);
                })
                .findFirst().orElse(null);
    }

    String stringField(JsonNode document, String fieldName) {
        if (document == null) {
            return null;
        }
        JsonNode value = document.path("fields").path(fieldName);
        for (String type : List.of("stringValue", "integerValue", "doubleValue", "booleanValue")) {
            if (value.has(type)) {
                return value.path(type).asText();
            }
        }
        return null;
    }

    boolean nullField(JsonNode document, String fieldName) {
        return document != null && document.path("fields").path(fieldName).has("nullValue");
    }

    private String documentPath(String collection, String documentId) {
        return collectionPath(collection) + "/" + encode(documentId);
    }

    private String collectionPath(String collection) {
        return baseUrl + "/v1/projects/" + encode(projectId)
                + "/databases/" + encode(DATABASE_ID) + "/documents/" + encode(collection);
    }

    private HttpResponse<String> send(URI uri) {
        try {
            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer owner")
                    .header("Accept", "application/json")
                    .GET().build();
            return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read the local Firestore emulator", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while reading the local Firestore emulator", exception);
        }
    }

    private JsonNode parseSuccess(HttpResponse<String> response, URI uri) {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("Firestore emulator read failed with HTTP "
                    + response.statusCode() + " for " + uri.getPath() + ": " + response.body());
        }
        try {
            return json.readTree(response.body());
        } catch (IOException exception) {
            throw new IllegalStateException("Firestore emulator returned invalid JSON", exception);
        }
    }

    private String encode(String segment) {
        return URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
