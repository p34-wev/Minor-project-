/**
 * StrengthMeter.java
 *
 * SRS Mapping : Future Enhancement - Strength Meter
 * DFD Mapping : New Process - "Evaluate Strength"
 *               INPUT  : password length, pool size
 *               OUTPUT : StrengthResult (rating + entropy + progress value)
 *
 * Formula : entropy (bits) = length × log₂(poolSize)
 *
 * Thresholds (per spec):
 *   < 40 bits  → Weak
 *   40-59 bits → Medium
 *   60-79 bits → Strong
 *   80+ bits   → Very Strong
 */
public class StrengthMeter {

    // ------------------------------------------------------------------ //
    // Threshold constants                                                  //
    // ------------------------------------------------------------------ //
    public static final double THRESHOLD_WEAK   =  0.0;
    public static final double THRESHOLD_MEDIUM = 40.0;
    public static final double THRESHOLD_STRONG = 60.0;
    public static final double THRESHOLD_VSTRONG= 80.0;

    // ------------------------------------------------------------------ //
    // Rating enum                                                          //
    // ------------------------------------------------------------------ //
    public enum Rating {
        WEAK("Weak", 25),
        MEDIUM("Medium", 50),
        STRONG("Strong", 75),
        VERY_STRONG("Very Strong", 100);

        public final String label;
        public final int    progressValue; // 0-100 for JProgressBar

        Rating(String label, int progressValue) {
            this.label = label;
            this.progressValue = progressValue;
        }
    }

    // ------------------------------------------------------------------ //
    // Result class                                                         //
    // ------------------------------------------------------------------ //
    public static final class StrengthResult {
        public final double entropy;        // bits
        public final Rating rating;
        public final String displayText;   // e.g. "Strong  (72.3 bits)"

        public StrengthResult(double entropy, Rating rating) {
            this.entropy = entropy;
            this.rating  = rating;
            this.displayText = String.format("%s  (%.1f bits)", rating.label, entropy);
        }
    }

    // ------------------------------------------------------------------ //
    // Public API                                                           //
    // ------------------------------------------------------------------ //

    /**
     * Evaluates password strength from length and pool size.
     *
     * @param length   password length (characters)
     * @param poolSize number of unique characters in the pool
     * @return StrengthResult
     */
    public static StrengthResult evaluate(int length, int poolSize) {
        if (poolSize <= 1 || length <= 0) {
            return new StrengthResult(0.0, Rating.WEAK);
        }

        double entropy = length * log2(poolSize);
        Rating rating;

        if (entropy < THRESHOLD_MEDIUM) {
            rating = Rating.WEAK;
        } else if (entropy < THRESHOLD_STRONG) {
            rating = Rating.MEDIUM;
        } else if (entropy < THRESHOLD_VSTRONG) {
            rating = Rating.STRONG;
        } else {
            rating = Rating.VERY_STRONG;
        }

        return new StrengthResult(entropy, rating);
    }

    // ------------------------------------------------------------------ //
    // Math helper                                                          //
    // ------------------------------------------------------------------ //
    private static double log2(double x) {
        return Math.log(x) / Math.log(2.0);
    }
}
