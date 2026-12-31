package live.irisyle.roleplaytools.version;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import live.irisyle.roleplaytools.RoleplayToolsConstants;

/**
 * Asynchronous update checker against the public GitHub Releases API for Jemma's Roleplay Tools.
 *
 * <p>Never blocks the server tick thread and fails gracefully when offline or before a first public
 * release exists.
 */
public final class ModUpdateChecker {

    private static final URI LATEST_RELEASE_API =
            URI.create(
                    "https://api.github.com/repos/JemmaSinclair/jemmas-roleplay-tools/releases/latest");
    private static final String DEFAULT_RELEASES_URL =
            "https://github.com/JemmaSinclair/jemmas-roleplay-tools/releases";

    private static final HttpClient HTTP_CLIENT =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private ModUpdateChecker() {
        // Utility class
    }

    public enum Status {
        UP_TO_DATE,
        UPDATE_AVAILABLE,
        NO_RELEASES_YET,
        ERROR
    }

    public record UpdateResult(
            Status status, String currentVersion, String latestVersion, String releaseUrl) {}

    /**
     * Checks GitHub Releases asynchronously and returns a structured {@link UpdateResult}.
     *
     * @param currentVersion the installed mod version
     */
    public static CompletableFuture<UpdateResult> checkAsync(String currentVersion) {
        HttpRequest request =
                HttpRequest.newBuilder(LATEST_RELEASE_API)
                        .timeout(Duration.ofSeconds(5))
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", RoleplayToolsConstants.MOD_ID + "/" + currentVersion)
                        .GET()
                        .build();

        return HTTP_CLIENT
                .sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> parseResponse(currentVersion, response))
                .exceptionally(
                        ex ->
                                new UpdateResult(
                                        Status.ERROR, currentVersion, "", DEFAULT_RELEASES_URL));
    }

    private static UpdateResult parseResponse(
            String currentVersion, HttpResponse<String> response) {
        int code = response.statusCode();
        if (code == 404) {
            return new UpdateResult(
                    Status.NO_RELEASES_YET, currentVersion, "", DEFAULT_RELEASES_URL);
        }
        if (code < 200 || code >= 300) {
            return new UpdateResult(Status.ERROR, currentVersion, "", DEFAULT_RELEASES_URL);
        }

        try {
            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            String tag = json.has("tag_name") ? json.get("tag_name").getAsString() : "";
            String url =
                    json.has("html_url") ? json.get("html_url").getAsString() : DEFAULT_RELEASES_URL;
            String latest = stripLeadingV(tag);
            if (latest.isBlank()) {
                return new UpdateResult(Status.ERROR, currentVersion, "", url);
            }

            if (compareVersions(currentVersion, latest) < 0) {
                return new UpdateResult(Status.UPDATE_AVAILABLE, currentVersion, latest, url);
            }
            return new UpdateResult(Status.UP_TO_DATE, currentVersion, latest, url);
        } catch (RuntimeException ex) {
            return new UpdateResult(Status.ERROR, currentVersion, "", DEFAULT_RELEASES_URL);
        }
    }

    /** Strips an optional leading {@code v} or {@code V} from a version tag. */
    public static String stripLeadingV(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("v") || trimmed.startsWith("V")) {
            return trimmed.substring(1);
        }
        return trimmed;
    }

    /**
     * Compares two semantic version strings (e.g. {@code "0.1.0-alpha.1"} vs {@code "0.1.0"}).
     *
     * @return negative if {@code a < b}, zero if equal, positive if {@code a > b}
     */
    public static int compareVersions(String a, String b) {
        String cleanA = stripLeadingV(a);
        String cleanB = stripLeadingV(b);

        String[] splitA = cleanA.split("-", 2);
        String[] splitB = cleanB.split("-", 2);

        String[] numsA = splitA[0].split("\\.");
        String[] numsB = splitB[0].split("\\.");
        int maxLen = Math.max(numsA.length, numsB.length);

        for (int i = 0; i < maxLen; i++) {
            int valA = i < numsA.length ? parseIntSafe(numsA[i]) : 0;
            int valB = i < numsB.length ? parseIntSafe(numsB[i]) : 0;
            if (valA != valB) {
                return Integer.compare(valA, valB);
            }
        }

        boolean preA = splitA.length > 1 && !splitA[1].isBlank();
        boolean preB = splitB.length > 1 && !splitB[1].isBlank();
        if (preA && !preB) {
            return -1; // Pre-release is older than the corresponding release
        }
        if (!preA && preB) {
            return 1;
        }
        if (preA) {
            return splitA[1].compareToIgnoreCase(splitB[1]);
        }
        return 0;
    }

    private static int parseIntSafe(String part) {
        try {
            return Integer.parseInt(part.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }
}
