import java.awt.Color;
import java.awt.Font;

/**
 * Theme.java
 *
 * Central colour and font constants for the entire application.
 * Change the theme from ONE place; every UI component reads from here.
 *
 * Two themes: DARK (default) and LIGHT.
 * Toggle by swapping the current() reference.
 */
public final class Theme {

    // ------------------------------------------------------------------ //
    // Font family (Segoe UI on Windows, SansSerif fallback on Linux/Mac)  //
    // ------------------------------------------------------------------ //
    public static final String FONT_FAMILY     = "Segoe UI";
    public static final Font   FONT_LABEL      = new Font(FONT_FAMILY, Font.PLAIN,  13);
    public static final Font   FONT_LABEL_BOLD = new Font(FONT_FAMILY, Font.BOLD,   13);
    public static final Font   FONT_TITLE      = new Font(FONT_FAMILY, Font.BOLD,   22);
    public static final Font   FONT_SUBTITLE   = new Font(FONT_FAMILY, Font.PLAIN,  11);
    public static final Font   FONT_PASSWORD   = new Font(Font.MONOSPACED, Font.BOLD, 18);
    public static final Font   FONT_BUTTON     = new Font(FONT_FAMILY, Font.BOLD,   13);
    public static final Font   FONT_SMALL      = new Font(FONT_FAMILY, Font.PLAIN,  11);

    // ------------------------------------------------------------------ //
    // Strength colours (shared between themes)                            //
    // ------------------------------------------------------------------ //
    public static final Color COLOR_WEAK       = new Color(0xE53935); // red
    public static final Color COLOR_MEDIUM     = new Color(0xFF8F00); // orange
    public static final Color COLOR_STRONG     = new Color(0xC6D600); // yellow-green
    public static final Color COLOR_VSTRONG    = new Color(0x43A047); // green
    public static final Color COLOR_SAFE       = new Color(0x43A047); // green
    public static final Color COLOR_BREACH     = new Color(0xE53935); // red
    public static final Color COLOR_OFFLINE    = new Color(0x9E9E9E); // grey

    // ------------------------------------------------------------------ //
    // DARK theme                                                          //
    // ------------------------------------------------------------------ //
    public static final Theme DARK = new Theme(
        "Dark",
        new Color(0x0D1B2A),   // background (deep navy)
        new Color(0x1B2838),   // card background
        new Color(0x243447),   // card border / separator
        new Color(0x00BCD4),   // accent (teal)
        new Color(0x00ACC1),   // accent darker (hover)
        new Color(0xE0F7FA),   // primary text
        new Color(0xB0BEC5),   // secondary text (labels)
        new Color(0x263238),   // input background
        new Color(0x546E7A),   // input border
        new Color(0xFFFFFF),   // input text
        new Color(0x1A2744),   // header gradient start
        new Color(0x0D2137),   // header gradient end
        new Color(0x0D1B2A),   // generate button gradient start
        new Color(0x007090),   // generate button gradient end
        new Color(0xE0F7FA),   // button text
        new Color(0x00838F),   // button hover
        new Color(0x006064),   // button pressed
        new Color(0x1E3A5F)    // history panel background
    );

    // ------------------------------------------------------------------ //
    // LIGHT theme                                                          //
    // ------------------------------------------------------------------ //
    public static final Theme LIGHT = new Theme(
        "Light",
        new Color(0xF5F7FA),   // background (light grey)
        new Color(0xFFFFFF),   // card background
        new Color(0xDDE3EA),   // card border
        new Color(0x0277BD),   // accent (blue)
        new Color(0x01579B),   // accent darker
        new Color(0x1A1A2E),   // primary text
        new Color(0x424242),   // secondary text
        new Color(0xF0F4F8),   // input background
        new Color(0xB0BEC5),   // input border
        new Color(0x1A1A2E),   // input text
        new Color(0x0277BD),   // header gradient start
        new Color(0x01579B),   // header gradient end
        new Color(0x0277BD),   // generate button gradient start
        new Color(0x01579B),   // generate button gradient end
        new Color(0xFFFFFF),   // button text
        new Color(0x0288D1),   // button hover
        new Color(0x0277BD),   // button pressed
        new Color(0xE3EAF2)    // history panel background
    );

    // ------------------------------------------------------------------ //
    // Active theme reference (mutable — changed by toggle button)         //
    // ------------------------------------------------------------------ //
    private static Theme current = DARK;

    public static Theme current() { return current; }
    public static void  setCurrent(Theme t) { current = t; }
    public static boolean isDark() { return current == DARK; }

    // ------------------------------------------------------------------ //
    // Instance fields                                                      //
    // ------------------------------------------------------------------ //
    public final String name;
    public final Color  background;
    public final Color  cardBg;
    public final Color  cardBorder;
    public final Color  accent;
    public final Color  accentDark;
    public final Color  textPrimary;
    public final Color  textSecondary;
    public final Color  inputBg;
    public final Color  inputBorder;
    public final Color  inputText;
    public final Color  headerGradientStart;
    public final Color  headerGradientEnd;
    public final Color  btnGradStart;
    public final Color  btnGradEnd;
    public final Color  btnText;
    public final Color  btnHover;
    public final Color  btnPressed;
    public final Color  historyBg;

    private Theme(String name,
                  Color background, Color cardBg, Color cardBorder,
                  Color accent, Color accentDark,
                  Color textPrimary, Color textSecondary,
                  Color inputBg, Color inputBorder, Color inputText,
                  Color headerGradientStart, Color headerGradientEnd,
                  Color btnGradStart, Color btnGradEnd,
                  Color btnText, Color btnHover, Color btnPressed,
                  Color historyBg) {
        this.name               = name;
        this.background         = background;
        this.cardBg             = cardBg;
        this.cardBorder         = cardBorder;
        this.accent             = accent;
        this.accentDark         = accentDark;
        this.textPrimary        = textPrimary;
        this.textSecondary      = textSecondary;
        this.inputBg            = inputBg;
        this.inputBorder        = inputBorder;
        this.inputText          = inputText;
        this.headerGradientStart= headerGradientStart;
        this.headerGradientEnd  = headerGradientEnd;
        this.btnGradStart       = btnGradStart;
        this.btnGradEnd         = btnGradEnd;
        this.btnText            = btnText;
        this.btnHover           = btnHover;
        this.btnPressed         = btnPressed;
        this.historyBg          = historyBg;
    }

    // ------------------------------------------------------------------ //
    // Strength → colour mapping (used by strength bar and password border) //
    // ------------------------------------------------------------------ //
    public static Color strengthColor(StrengthMeter.Rating rating) {
        switch (rating) {
            case WEAK:       return COLOR_WEAK;
            case MEDIUM:     return COLOR_MEDIUM;
            case STRONG:     return COLOR_STRONG;
            case VERY_STRONG:return COLOR_VSTRONG;
            default:         return COLOR_OFFLINE;
        }
    }
}
