import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

/**
 * PasswordGenerator.java
 *
 * SRS Mapping : FR2 (Generate Password), FR3 (Mix of all character types)
 * DFD Mapping : Process 3.1 - Get Character Set  (D1 Character Set)
 *               Process 3.2 - Select Random Character
 *               Process 3.3 - Append and Check Length
 *
 * Responsibility:
 *   Builds the character pool from selected categories, guarantees at least
 *   one character from each selected category, fills remaining slots randomly,
 *   then shuffles the result with Fisher-Yates using SecureRandom.
 *   NEVER uses java.util.Random.
 */
public class PasswordGenerator {

    // ------------------------------------------------------------------ //
    // DFD 3.1 - Get Character Set  (D1: Character Set data store)         //
    // These are compile-time constants -- no database needed per SRS.     //
    // ------------------------------------------------------------------ //
    private static final String UPPER_ALL   = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWER_ALL   = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS_ALL  = "0123456789";
    private static final String SPECIAL_ALL = "!@#$%^&*()-_=+[]{}|;:,.<>?/~`";

    // Characters removed when "Exclude confusing characters" is ON
    // O, 0, l, 1, I  (letter O, digit 0, lowercase l, digit 1, letter I)
    private static final String CONFUSING = "O0l1I";

    // SecureRandom -- cryptographically strong, never java.util.Random
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    // ------------------------------------------------------------------ //
    // Public generation method                                             //
    // ------------------------------------------------------------------ //

    /**
     * DFD 3.1 -> 3.2 -> 3.3
     *
     * Generates a password according to the supplied options.
     *
     * Algorithm (guarantees at least one char from each selected category):
     *  1. Build the pool for each enabled category (strip confusing chars if needed).
     *  2. Pick exactly one char from each non-empty category pool -> mandatory chars.
     *  3. Fill the remaining (length - mandatory count) slots from the combined pool.
     *  4. Fisher-Yates shuffle the entire char array with SecureRandom.
     *  5. Return as String.
     *
     * @param length         desired password length (already validated: 4-64)
     * @param useUpper       include uppercase letters
     * @param useLower       include lowercase letters
     * @param useDigits      include digits
     * @param useSpecial     include special characters
     * @param excludeConfuse strip O,0,l,1,I from the pool
     * @return generated password string
     */
    public static String generate(int length,
                                  boolean useUpper,
                                  boolean useLower,
                                  boolean useDigits,
                                  boolean useSpecial,
                                  boolean excludeConfuse) {

        // --- Step 1: Build per-category pools ----------------------------
        List<String> categoryPools = new ArrayList<>();
        if (useUpper)   categoryPools.add(filterConfusing(UPPER_ALL,   excludeConfuse));
        if (useLower)   categoryPools.add(filterConfusing(LOWER_ALL,   excludeConfuse));
        if (useDigits)  categoryPools.add(filterConfusing(DIGITS_ALL,  excludeConfuse));
        if (useSpecial) categoryPools.add(filterConfusing(SPECIAL_ALL, excludeConfuse));

        // Remove any pool that became empty after confusing-char filtering
        categoryPools.removeIf(String::isEmpty);

        if (categoryPools.isEmpty()) {
            throw new IllegalArgumentException(
                    "No characters available after filtering.");
        }

        // Combined pool for random fill
        StringBuilder combinedSB = new StringBuilder();
        for (String pool : categoryPools) combinedSB.append(pool);
        String combinedPool = combinedSB.toString();

        // --- Step 2: Guarantee one char per category (DFD 3.2) -----------
        char[] password = new char[length];
        int idx = 0;

        int mandatoryCount = Math.min(categoryPools.size(), length);
        for (int i = 0; i < mandatoryCount; i++) {
            String pool = categoryPools.get(i);
            password[idx++] = pool.charAt(
                    SECURE_RANDOM.nextInt(pool.length()));
        }

        // --- Step 3: Fill remaining slots (DFD 3.3) ----------------------
        while (idx < length) {
            password[idx++] = combinedPool.charAt(
                    SECURE_RANDOM.nextInt(combinedPool.length()));
        }

        // --- Step 4: Fisher-Yates shuffle --------------------------------
        for (int i = length - 1; i > 0; i--) {
            int j = SECURE_RANDOM.nextInt(i + 1);
            char tmp = password[i];
            password[i] = password[j];
            password[j] = tmp;
        }

        return new String(password);
    }

    // ------------------------------------------------------------------ //
    // Helpers                                                              //
    // ------------------------------------------------------------------ //

    /**
     * DFD 3.1 helper - strips confusing characters from a pool string.
     */
    private static String filterConfusing(String pool, boolean excludeConfuse) {
        if (!excludeConfuse) return pool;
        StringBuilder sb = new StringBuilder();
        for (char c : pool.toCharArray()) {
            if (CONFUSING.indexOf(c) == -1) sb.append(c);
        }
        return sb.toString();
    }

    /**
     * Returns the effective combined pool size for entropy calculation.
     * Called by StrengthMeter.
     */
    public static int getPoolSize(boolean useUpper, boolean useLower,
                                  boolean useDigits, boolean useSpecial,
                                  boolean excludeConfuse) {
        int size = 0;
        if (useUpper)   size += filterConfusing(UPPER_ALL,   excludeConfuse).length();
        if (useLower)   size += filterConfusing(LOWER_ALL,   excludeConfuse).length();
        if (useDigits)  size += filterConfusing(DIGITS_ALL,  excludeConfuse).length();
        if (useSpecial) size += filterConfusing(SPECIAL_ALL, excludeConfuse).length();
        return size;
    }
}
