pimport java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;

/**
 * BreachChecker.java
 *
 * SRS Mapping : Future Enhancement - HIBP Breach Check (Section 3 of spec)
 * DFD Mapping : New Process (extension to DFD) - "Breach Check Process"
 *               INPUT  : Generated password (checked locally via SHA-1 prefix)
 *               OUTPUT : BreachResult (SAFE / FOUND / OFFLINE)
 *
 * Privacy guarantee (k-anonymity):
 *   - SHA-1 of password is computed LOCALLY.
 *   - ONLY the first 5 hex characters are sent to the API.
 *   - The suffix is matched LOCALLY from the API response.
 *   - The full password NEVER leaves the device.
 *   - Passwords are NEVER logged or printed.
 *
 * API: https://api.pwnedpasswords.com/range/{first5}
 * No API key required.
 *
 * Requires: JDK 11+ (java.net.http.HttpClient)
 */
public class BreachChecker {

    // Timeout constants
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT  = Duration.ofSeconds(8);

    // Singleton HttpClient (thread-safe, reuse across calls)
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .build();

    // ------------------------------------------------------------------ //
    // Result enum                                                          //
    // ------------------------------------------------------------------ //
    public enum Status {
        SAFE,    // password not found in breach database
        FOUND,   // password found in breach database
        OFFLINE  // could not reach API (network error / timeout)
    }

    public static final class BreachResult {
        public final Status status;
        public final int    count;  // how many times found (0 if SAFE/OFFLINE)

        public BreachResult(Status status, int count) {
            this.status = status;
            this.count  = count;
        }
    }

    // ------------------------------------------------------------------ //
    // Main public method                                                   //
    // ------------------------------------------------------------------ //

    /**
     * Checks whether the supplied password appears in the HIBP database.
     *
     * Privacy:  Only the first 5 chars of the SHA-1 hash are sent over the network.
     * Blocking: This method performs a network call — MUST be called off the EDT
     *           (use SwingWorker in the UI layer).
     *
     * @param password the generated password to check
     *                 (treated as sensitive — never logged)
     * @return BreachResult with status SAFE, FOUND, or OFFLINE
     */
    public static BreachResult check(String password) {
        try {
            // Step 1: Compute SHA-1 hash locally
            String sha1 = sha1Hex(password);

            // Step 2: Split into prefix (first 5) and suffix (remaining 35)
            String prefix = sha1.substring(0, 5).toUpperCase();
            String suffix = sha1.substring(5).toUpperCase();

            // Step 3: Query the HIBP range endpoint with ONLY the prefix
            String url = "https://api.pwnedpasswords.com/range/" + prefix;
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Add-Padding", "true") // HIBP padding for extra privacy
                    .GET()
                    .build();

            HttpResponse<String> response = HTTP_CLIENT.send(
                    request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                // Non-200 from API — treat as offline to stay safe
                return new BreachResult(Status.OFFLINE, 0);
            }

            // Step 4: Match suffix locally from the response body
            // Response format: SUFFIX:COUNT\r\n per line
            String body = response.body();
            for (String line : body.split("\r?\n")) {
                line = line.trim();
                if (line.isEmpty()) continue;

                // Split on first colon only
                int colon = line.indexOf(':');
                if (colon == -1) continue;

                String lineSuffix = line.substring(0, colon).toUpperCase();
                if (lineSuffix.equals(suffix)) {
                    // Found — parse count
                    int count = 0;
                    try {
                        count = Integer.parseInt(line.substring(colon + 1).trim());
                    } catch (NumberFormatException ignored) {
                        count = 1;
                    }
                    return new BreachResult(Status.FOUND, count);
                }
            }

            // Suffix not in list — password is safe
            return new BreachResult(Status.SAFE, 0);

        } catch (IOException | InterruptedException e) {
            // Network failure / timeout / interrupt — degrade gracefully
            Thread.currentThread().interrupt(); // restore interrupt flag if interrupted
            return new BreachResult(Status.OFFLINE, 0);
        } catch (NoSuchAlgorithmException e) {
            // SHA-1 is guaranteed present in all JDKs — should never happen
            return new BreachResult(Status.OFFLINE, 0);
        }
    }

    // ------------------------------------------------------------------ //
    // SHA-1 helper                                                         //
    // ------------------------------------------------------------------ //

    /**
     * Computes the SHA-1 hash of the given string (UTF-8 encoded)
     * and returns it as an uppercase hex string (40 characters).
     *
     * @param input the string to hash (never logged)
     * @return 40-character uppercase hex SHA-1 string
     */
    private static String sha1Hex(String input) throws NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) {
            sb.append(String.format("%02X", b & 0xFF));
        }
        return sb.toString();
    }
}
