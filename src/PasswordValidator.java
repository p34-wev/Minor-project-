/**
 * PasswordValidator.java
 *
 * SRS Mapping : FR1 (Length Input), FR3 (Validation Messages)
 * DFD Mapping : Process 1.0 - Input Validation
 *               Process 2.0 - Validate Length
 *
 * Responsibility: Validates all user inputs before password generation begins.
 * Returns a ValidationResult so the UI can show precise, friendly messages.
 */
public class PasswordValidator {

    // SRS: Range 8-64, default 12
    public static final int MIN_LENGTH = 4;
    public static final int MAX_LENGTH = 64;
    public static final int DEFAULT_LENGTH = 12;

    /**
     * Immutable result object returned by every validate call.
     * isValid == true  -> proceed with generation
     * isValid == false -> show message to user, do NOT generate
     */
    public static final class ValidationResult {
        public final boolean isValid;
        public final String message;
        public final int length; // only meaningful when isValid == true

        private ValidationResult(boolean isValid, String message, int length) {
            this.isValid = isValid;
            this.message = message;
            this.length = length;
        }

        public static ValidationResult ok(int length) {
            return new ValidationResult(true, "OK", length);
        }

        public static ValidationResult fail(String message) {
            return new ValidationResult(false, message, -1);
        }
    }

    /**
     * DFD 1.0 - Input Validation
     * DFD 2.0 - Validate Length
     *
     * Validates the raw text from the length field.
     * SRS Rules:
     *   - Empty input          -> "Please enter a password length."
     *   - Non-numeric input    -> "Length must be a whole number."
     *   - Zero / negative      -> "Length must be at least 8."
     *   - Too large (> 64)     -> "Length cannot exceed 64 characters."
     *   - Valid range 4 to 64  -> OK
     *
     * @param rawInput  the string from the JTextField / JSlider
     * @return ValidationResult
     */
    public static ValidationResult validateLengthInput(String rawInput) {
        // FR1: Empty input check
        if (rawInput == null || rawInput.trim().isEmpty()) {
            return ValidationResult.fail("⚠ Please enter a password length.");
        }

        // FR1: Non-numeric check 
        int length;
        try {
            length = Integer.parseInt(rawInput.trim());
        } catch (NumberFormatException e) {
            return ValidationResult.fail("⚠ Length must be a whole number (no letters or symbols).");
        }

        // FR1: Zero / negative check
        if (length <= 0) {
            return ValidationResult.fail("⚠ Length must be greater than zero. Minimum is " + MIN_LENGTH + ".");
        }

        if (length < MIN_LENGTH) {
            return ValidationResult.fail("⚠ Length must be at least " + MIN_LENGTH + " (so every character category can be included).");
        }

        // FR1: Too large check
        if (length > MAX_LENGTH) {
            return ValidationResult.fail("⚠ Length cannot exceed " + MAX_LENGTH + " characters.");
        }

        return ValidationResult.ok(length);
    }

    /**
     * DFD 1.0 - Input Validation (category selection)
     *
     * At least one checkbox must be selected.
     *
     * @param useUpper    uppercase checkbox state
     * @param useLower    lowercase checkbox state
     * @param useDigits   numbers checkbox state
     * @param useSpecial  special characters checkbox state
     * @return ValidationResult
     */
    public static ValidationResult validateCategories(
            boolean useUpper, boolean useLower,
            boolean useDigits, boolean useSpecial) {

        if (!useUpper && !useLower && !useDigits && !useSpecial) {
            return ValidationResult.fail("⚠ Please select at least one character category.");
        }
        return ValidationResult.ok(0); // length unused here
    }
}
