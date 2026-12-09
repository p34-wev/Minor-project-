import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import java.awt.*;
import java.awt.datatransfer.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ExecutionException;

/**
 * MainFrame.java
 *
 * SRS Mapping : FR1-FR5 (all functional requirements)
 * DFD Mapping : Process 4.0 - Display Password
 *               Orchestrates all other processes via event listeners.
 *
 * Layout: Three rounded "card" sections -- Input, Action, Output -- plus
 *         a gradient header banner and a session history panel.
 *
 * UI Thread safety: all Swing mutations happen on the EDT.
 *                   BreachChecker runs in a SwingWorker.
 */
public class MainFrame extends JFrame {

    // ------------------------------------------------------------------ //
    // Session history (FR5 future enhancement -- in memory only, max 5)  //
    // ------------------------------------------------------------------ //
    private static final int HISTORY_MAX = 5;
    private final Deque<String> history = new ArrayDeque<>(HISTORY_MAX + 1);

    // ------------------------------------------------------------------ //
    // UI components (fields so event listeners can reference them)        //
    // ------------------------------------------------------------------ //
    // Input card
    private JSlider      lengthSlider;
    private JTextField   lengthField;
    private JCheckBox    cbUpper, cbLower, cbDigits, cbSpecial, cbExclude;

    // Action card
    private RoundedButton btnGenerate;
    private RoundedButton btnCopy;
    private RoundedButton btnReset;
    private RoundedButton btnToggleShow;
    private RoundedButton btnThemeToggle;
    private RoundedButton btnInstall;

    // Output card
    private JTextField   passwordField;
    private JProgressBar strengthBar;
    private JLabel       strengthLabel;
    private JLabel       breachLabel;
    private JLabel       validationLabel;
    private JLabel       copiedLabel;

    // History
    private JList<String>            historyList;
    private DefaultListModel<String> historyModel;

    // Timer for "Copied!" fade
    private Timer copiedFadeTimer;
    // Timer for strength bar animation
    private Timer strengthAnimTimer;
    private int   strengthBarTarget = 0;
    private Color strengthBarColor  = Theme.COLOR_WEAK;

    // Main container panel (repainted on theme change)
    private JPanel mainPanel;

    // ------------------------------------------------------------------ //
    // Constructor                                                          //
    // ------------------------------------------------------------------ //
    public MainFrame() {
        super("Password Generator v2");
        initLookAndFeel();
        buildUI();
        wireEvents();
        pack();
        setMinimumSize(new Dimension(620, 760));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        applyTheme();
    }

    // ------------------------------------------------------------------ //
    // Look and Feel -- Nimbus preferred, fallback to default              //
    // ------------------------------------------------------------------ //
    private void initLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
        } catch (Exception e) {
            // Nimbus not available -- use default L&F, no crash
        }
    }

    // ================================================================== //
    // UI CONSTRUCTION                                                      //
    // ================================================================== //

    private void buildUI() {
        mainPanel = new JPanel(new BorderLayout(0, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Theme.current().background);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        mainPanel.setOpaque(false);
        setContentPane(mainPanel);

        // Header + utility buttons in a wrapper
        mainPanel.add(buildHeader(), BorderLayout.NORTH);

        // Centre scroll pane containing all cards
        JPanel centre = new JPanel();
        centre.setLayout(new BoxLayout(centre, BoxLayout.Y_AXIS));
        centre.setOpaque(false);
        centre.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));

        centre.add(buildInputCard());
        centre.add(Box.createVerticalStrut(10));
        centre.add(buildActionCard());
        centre.add(Box.createVerticalStrut(10));
        centre.add(buildOutputCard());
        centre.add(Box.createVerticalStrut(10));
        centre.add(buildHistoryCard());
        centre.add(Box.createVerticalStrut(10));

        JScrollPane scroll = new JScrollPane(centre,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(null);
        mainPanel.add(scroll, BorderLayout.CENTER);
    }

    // ------------------------------------------------------------------ //
    // Header with gradient + Java2D lock icon                             //
    // ------------------------------------------------------------------ //
    private JPanel buildHeader() {
        JPanel header = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                // Gradient background
                Theme t = Theme.current();
                GradientPaint gp = new GradientPaint(0, 0, t.headerGradientStart,
                        getWidth(), getHeight(), t.headerGradientEnd);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());

                // Draw Java2D lock icon
                drawLockIcon(g2, 22, (getHeight() - 38) / 2, 38);

                // Title text
                g2.setFont(Theme.FONT_TITLE);
                g2.setColor(new Color(0xE0F7FA));
                g2.drawString("Password Generator", 76, getHeight() / 2 + 6);

                // Subtitle
                g2.setFont(Theme.FONT_SUBTITLE);
                g2.setColor(new Color(0x80DEEA));
                g2.drawString("Secure  |  Breach-Checked  |  v2.0", 76, getHeight() / 2 + 22);

                g2.dispose();
            }
        };
        header.setPreferredSize(new Dimension(0, 80));
        header.setOpaque(false);

        // Theme toggle button positioned top-right
        btnThemeToggle = new RoundedButton("Light Mode");
        btnThemeToggle.setFont(Theme.FONT_SMALL);
        btnThemeToggle.setPreferredSize(new Dimension(100, 28));

        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        topRight.setOpaque(false);
        btnInstall = new RoundedButton("Install");
        btnInstall.setFont(Theme.FONT_SMALL);
        btnInstall.setPreferredSize(new Dimension(90, 28));
        btnInstall.setToolTipText("Install this Windows package for the current user");
        topRight.add(btnInstall);
        topRight.add(btnThemeToggle);

        JPanel outerHeader = new JPanel(new BorderLayout());
        outerHeader.setOpaque(false);
        outerHeader.add(header, BorderLayout.CENTER);
        outerHeader.add(topRight, BorderLayout.EAST);
        return outerHeader;
    }

    /** Draws a simple padlock using Java2D shapes only (no image files). */
    private void drawLockIcon(Graphics2D g2, int x, int y, int size) {
        g2.setColor(new Color(0x00BCD4));
        int bodyW = (int) (size * 0.65);
        int bodyH = (int) (size * 0.50);
        int bodyX = x + (size - bodyW) / 2;
        int bodyY = y + size - bodyH;

        // Shackle (arc -- top half of lock)
        int shacW = (int) (bodyW * 0.55);
        int shacH = (int) (size * 0.55);
        int shacX = x + (size - shacW) / 2;
        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawArc(shacX, y, shacW, shacH, 0, 180);

        // Lock body (filled rectangle with rounded corners)
        g2.setStroke(new BasicStroke(1f));
        g2.fillRoundRect(bodyX, bodyY, bodyW, bodyH, 8, 8);

        // Keyhole dot
        g2.setColor(Theme.current().headerGradientStart);
        int khR = (int) (bodyW * 0.18);
        g2.fillOval(bodyX + bodyW / 2 - khR, bodyY + bodyH / 4 - khR, khR * 2, khR * 2);
        g2.fillRect(bodyX + bodyW / 2 - khR / 2, bodyY + bodyH / 4, khR, bodyH / 3);
    }

    // ------------------------------------------------------------------ //
    // INPUT CARD                                                           //
    // ------------------------------------------------------------------ //
    private JPanel buildInputCard() {
        JPanel card = createCard("[Options]");

        // --- Length row ---
        JPanel lengthRow = new JPanel(new GridBagLayout());
        lengthRow.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();

        JLabel lblLen = styledLabel("Password Length:");
        gc.gridx = 0; gc.gridy = 0;
        gc.insets = new Insets(0, 0, 0, 8);
        gc.anchor = GridBagConstraints.WEST;
        lengthRow.add(lblLen, gc);

        lengthSlider = new JSlider(PasswordValidator.MIN_LENGTH,
                PasswordValidator.MAX_LENGTH,
                PasswordValidator.DEFAULT_LENGTH);
        lengthSlider.setOpaque(false);
        lengthSlider.setMajorTickSpacing(20);
        lengthSlider.setMinorTickSpacing(4);
        lengthSlider.setPaintTicks(true);
        lengthSlider.setPaintLabels(true);
        lengthSlider.setForeground(Theme.current().textSecondary);
        gc.gridx = 1; gc.weightx = 1.0; gc.fill = GridBagConstraints.HORIZONTAL;
        lengthRow.add(lengthSlider, gc);

        lengthField = new JTextField(
                String.valueOf(PasswordValidator.DEFAULT_LENGTH), 4);
        lengthField.setHorizontalAlignment(JTextField.CENTER);
        styleTextField(lengthField);
        gc.gridx = 2; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        gc.insets = new Insets(0, 8, 0, 0);
        lengthRow.add(lengthField, gc);

        lengthRow.setAlignmentX(LEFT_ALIGNMENT);
        card.add(lengthRow);
        card.add(Box.createVerticalStrut(10));

        // Validation message label
        validationLabel = new JLabel(" ");
        validationLabel.setFont(Theme.FONT_SMALL);
        validationLabel.setForeground(Theme.COLOR_WEAK);
        validationLabel.setAlignmentX(LEFT_ALIGNMENT);
        card.add(validationLabel);
        card.add(Box.createVerticalStrut(6));

        // --- Checkboxes ---
        JPanel cbPanel = new JPanel(new GridLayout(2, 3, 6, 4));
        cbPanel.setOpaque(false);
        cbUpper   = styledCheckbox("A-Z Uppercase", true);
        cbLower   = styledCheckbox("a-z Lowercase", true);
        cbDigits  = styledCheckbox("0-9 Numbers", true);
        cbSpecial = styledCheckbox("!@# Special", true);
        cbExclude = styledCheckbox("Exclude O,0,l,1,I", false);
        cbPanel.add(cbUpper);
        cbPanel.add(cbLower);
        cbPanel.add(cbDigits);
        cbPanel.add(cbSpecial);
        cbPanel.add(cbExclude);
        cbPanel.setAlignmentX(LEFT_ALIGNMENT);
        card.add(cbPanel);

        return card;
    }

    // ------------------------------------------------------------------ //
    // ACTION CARD                                                          //
    // ------------------------------------------------------------------ //
    private JPanel buildActionCard() {
        JPanel card = createCard("[Actions]");

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        btnRow.setOpaque(false);

        btnGenerate = new RoundedButton("Generate");
        btnGenerate.setPreferredSize(new Dimension(140, 40));
        btnGenerate.setFont(Theme.FONT_BUTTON);
        btnGenerate.setGradient(true);

        btnCopy = new RoundedButton("Copy");
        btnCopy.setPreferredSize(new Dimension(100, 36));

        btnToggleShow = new RoundedButton("Show/Hide");
        btnToggleShow.setPreferredSize(new Dimension(110, 36));

        btnReset = new RoundedButton("Reset");
        btnReset.setPreferredSize(new Dimension(100, 36));

        btnRow.add(btnGenerate);
        btnRow.add(btnCopy);
        btnRow.add(btnToggleShow);
        btnRow.add(btnReset);
        btnRow.setAlignmentX(LEFT_ALIGNMENT);
        card.add(btnRow);

        return card;
    }

    // ------------------------------------------------------------------ //
    // OUTPUT CARD                                                          //
    // ------------------------------------------------------------------ //
    private JPanel buildOutputCard() {
        JPanel card = createCard("[Generated Password]");

        // Password field
        passwordField = new JTextField();
        passwordField.setFont(Theme.FONT_PASSWORD);
        passwordField.setEditable(false);
        passwordField.setHorizontalAlignment(JTextField.CENTER);
        passwordField.setText("( click Generate )");
        styleTextField(passwordField);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        passwordField.setAlignmentX(LEFT_ALIGNMENT);
        card.add(passwordField);
        card.add(Box.createVerticalStrut(10));

        // Strength bar row
        JPanel strengthRow = new JPanel(new BorderLayout(8, 0));
        strengthRow.setOpaque(false);
        strengthRow.setAlignmentX(LEFT_ALIGNMENT);
        JLabel lblStrength = styledLabel("Strength:");
        lblStrength.setPreferredSize(new Dimension(70, 20));
        strengthBar = new JProgressBar(0, 100);
        strengthBar.setValue(0);
        strengthBar.setStringPainted(false);
        strengthBar.setPreferredSize(new Dimension(0, 16));
        strengthBar.setBorderPainted(false);
        strengthBar.setBackground(new Color(0x37474F));
        strengthBar.setForeground(Theme.COLOR_WEAK);
        strengthLabel = new JLabel("--");
        strengthLabel.setFont(Theme.FONT_LABEL_BOLD);
        strengthLabel.setForeground(Theme.current().textSecondary);
        strengthLabel.setPreferredSize(new Dimension(175, 20));
        strengthRow.add(lblStrength, BorderLayout.WEST);
        strengthRow.add(strengthBar, BorderLayout.CENTER);
        strengthRow.add(strengthLabel, BorderLayout.EAST);
        card.add(strengthRow);
        card.add(Box.createVerticalStrut(6));

        // Breach status label
        breachLabel = new JLabel("  ");
        breachLabel.setFont(Theme.FONT_LABEL_BOLD);
        breachLabel.setForeground(Theme.current().textSecondary);
        breachLabel.setAlignmentX(LEFT_ALIGNMENT);
        card.add(breachLabel);
        card.add(Box.createVerticalStrut(4));

        // "Copied!" label (hidden initially)
        copiedLabel = new JLabel(" ");
        copiedLabel.setFont(Theme.FONT_LABEL_BOLD);
        copiedLabel.setForeground(Theme.COLOR_SAFE);
        copiedLabel.setAlignmentX(LEFT_ALIGNMENT);
        card.add(copiedLabel);

        return card;
    }

    // ------------------------------------------------------------------ //
    // HISTORY CARD                                                         //
    // ------------------------------------------------------------------ //
    private JPanel buildHistoryCard() {
        JPanel card = createCard("[Session History - last " + HISTORY_MAX
                + " passwords, memory only]");

        historyModel = new DefaultListModel<>();
        historyList  = new JList<>(historyModel);
        historyList.setFont(Theme.FONT_PASSWORD.deriveFont(13f));
        historyList.setOpaque(true);
        historyList.setForeground(Theme.current().textPrimary);
        historyList.setBackground(Theme.current().historyBg);
        historyList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historyList.setCellRenderer(new HistoryCellRenderer());

        JScrollPane sp = new JScrollPane(historyList);
        sp.setPreferredSize(new Dimension(0, 115));
        sp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 115));
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setBorder(BorderFactory.createLineBorder(Theme.current().cardBorder));
        sp.setAlignmentX(LEFT_ALIGNMENT);
        card.add(sp);

        JLabel hint = new JLabel("  Double-click a password to copy it.");
        hint.setFont(Theme.FONT_SMALL);
        hint.setForeground(Theme.current().textSecondary);
        hint.setAlignmentX(LEFT_ALIGNMENT);
        card.add(Box.createVerticalStrut(4));
        card.add(hint);

        return card;
    }

    // ================================================================== //
    // EVENT WIRING                                                         //
    // ================================================================== //

    private void wireEvents() {

        // Slider <-> text field sync
        lengthSlider.addChangeListener(e -> {
            lengthField.setText(String.valueOf(lengthSlider.getValue()));
            updateStrengthLive();
        });

        lengthField.addActionListener(e -> syncSliderFromField());
        lengthField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                syncSliderFromField();
            }
        });

        // Category checkboxes update strength meter live
        ChangeListener cbChange = e -> updateStrengthLive();
        cbUpper.addChangeListener(cbChange);
        cbLower.addChangeListener(cbChange);
        cbDigits.addChangeListener(cbChange);
        cbSpecial.addChangeListener(cbChange);
        cbExclude.addChangeListener(cbChange);

        // Generate
        btnGenerate.addActionListener(e -> onGenerate());

        // Copy
        btnCopy.addActionListener(e -> onCopy());

        // Show/hide toggle
        btnToggleShow.addActionListener(e -> onToggleShow());

        // Reset
        btnReset.addActionListener(e -> onReset());

        // Theme toggle
        btnThemeToggle.addActionListener(e -> onToggleTheme());

        // Install the bundled Windows app for the current user
        btnInstall.addActionListener(e -> onInstall());

        // History: double-click to copy
        historyList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String sel = historyList.getSelectedValue();
                    if (sel != null && !sel.isEmpty()) {
                        // Strip the leading "1.  " prefix
                        int dotIdx = sel.indexOf(".  ");
                        String pwd = (dotIdx >= 0) ? sel.substring(dotIdx + 3) : sel;
                        copyText(pwd.trim());
                    }
                }
            }
        });
    }

    // ================================================================== //
    // ACTION HANDLERS                                                      //
    // ================================================================== //

    private void onInstall() {
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
            JOptionPane.showMessageDialog(this,
                    "The Install button is available in the Windows package.",
                    "Windows package required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        final File installScript;
        try {
            installScript = findBundledInstallScript();
        } catch (IOException | URISyntaxException | SecurityException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not locate the bundled installer:\n" + ex.getMessage(),
                    "Installation unavailable", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (installScript == null) {
            JOptionPane.showMessageDialog(this,
                    "This copy is not the self-contained Windows package. "
                    + "Build or download the Windows ZIP package, then open the app from it.",
                    "Windows package required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int choice = JOptionPane.showConfirmDialog(this,
                "Install Password Generator v2 for this Windows user and create a desktop shortcut?",
                "Install Password Generator v2", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        btnInstall.setEnabled(false);
        btnInstall.setText("Installing...");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                Process process = new ProcessBuilder(
                        "powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass",
                        "-File", installScript.getAbsolutePath(), "-Launch")
                        .redirectErrorStream(true)
                        .start();

                StringBuilder output = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        output.append(line).append(System.lineSeparator());
                    }
                }

                int exitCode = process.waitFor();
                if (exitCode != 0) {
                    throw new IOException("Installer exited with code " + exitCode
                            + (output.length() == 0 ? "." : ":\n" + output));
                }
                return output.toString();
            }

            @Override
            protected void done() {
                btnInstall.setEnabled(true);
                btnInstall.setText("Install");
                try {
                    get();
                    dispose();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Installation was interrupted.",
                            "Installation failed", JOptionPane.ERROR_MESSAGE);
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Installation failed:\n" + cause.getMessage(),
                            "Installation failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private File findBundledInstallScript() throws IOException, URISyntaxException {
        java.security.CodeSource codeSource = Main.class.getProtectionDomain().getCodeSource();
        if (codeSource == null) {
            throw new IOException("Application location is unavailable.");
        }
        File codeLocation = new File(codeSource.getLocation().toURI());
        File imageDirectory = codeLocation.isFile()
                ? codeLocation.getParentFile().getParentFile()
                : codeLocation;
        if (imageDirectory == null) {
            return null;
        }

        File executable = new File(imageDirectory, "PasswordGeneratorV2.exe");
        File runtime = new File(imageDirectory,
                "runtime" + File.separator + "bin" + File.separator
                + "server" + File.separator + "jvm.dll");
        File script = new File(imageDirectory, "Install.ps1");
        return executable.isFile() && runtime.isFile() && script.isFile() ? script : null;
    }

    /**
     * DFD 1.0 -> 2.0 -> 3.x -> 4.0
     * Main generate flow.
     */
    private void onGenerate() {
        // --- Validate length (FR1) ---
        PasswordValidator.ValidationResult lenResult =
                PasswordValidator.validateLengthInput(lengthField.getText());
        if (!lenResult.isValid) {
            showValidation(lenResult.message);
            return;
        }

        // --- Validate categories (FR3) ---
        PasswordValidator.ValidationResult catResult =
                PasswordValidator.validateCategories(
                        cbUpper.isSelected(), cbLower.isSelected(),
                        cbDigits.isSelected(), cbSpecial.isSelected());
        if (!catResult.isValid) {
            showValidation(catResult.message);
            return;
        }
        clearValidation();

        int length     = lenResult.length;
        boolean useUpper   = cbUpper.isSelected();
        boolean useLower   = cbLower.isSelected();
        boolean useDigits  = cbDigits.isSelected();
        boolean useSpecial = cbSpecial.isSelected();
        boolean exclude    = cbExclude.isSelected();

        // --- Generate password (FR2) ---
        String password = PasswordGenerator.generate(
                length, useUpper, useLower, useDigits, useSpecial, exclude);

        // --- Display result (FR4 -- DFD 4.0) ---
        displayPassword(password);

        // Strength meter
        int poolSize = PasswordGenerator.getPoolSize(
                useUpper, useLower, useDigits, useSpecial, exclude);
        StrengthMeter.StrengthResult strength =
                StrengthMeter.evaluate(length, poolSize);
        animateStrengthBar(strength);
        passwordField.setBorder(BorderFactory.createLineBorder(
                Theme.strengthColor(strength.rating), 2));

        // Session history
        addToHistory(password);

        // --- Breach check via SwingWorker (off EDT) ---
        breachLabel.setText("Checking breach database...");
        breachLabel.setForeground(Theme.current().accent);

        new BreachWorker(password, length, useUpper, useLower,
                useDigits, useSpecial, exclude, strength).execute();
    }

    /** Shows the password in the output field. */
    private void displayPassword(String password) {
        passwordField.setText(password);
        // Mark as "visible" (not hidden)
        passwordField.putClientProperty("hidden", Boolean.FALSE);
        passwordField.putClientProperty("realText", password);
        btnToggleShow.setText("Hide");
    }

    /** Copy current password to clipboard. */
    private void onCopy() {
        String real = (String) passwordField.getClientProperty("realText");
        if (real == null || real.isEmpty() || real.equals("( click Generate )")) {
            copiedLabel.setText("Nothing to copy -- generate first.");
            copiedLabel.setForeground(Theme.COLOR_MEDIUM);
            return;
        }
        copyText(real);
    }

    /** Copies text to system clipboard with a timed "Copied!" label. */
    private void copyText(String text) {
        try {
            StringSelection sel = new StringSelection(text);
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(sel, sel);
            copiedLabel.setText("Copied to clipboard!");
            copiedLabel.setForeground(Theme.COLOR_SAFE);
            if (copiedFadeTimer != null && copiedFadeTimer.isRunning()) {
                copiedFadeTimer.stop();
            }
            copiedFadeTimer = new Timer(2200, ev -> copiedLabel.setText(" "));
            copiedFadeTimer.setRepeats(false);
            copiedFadeTimer.start();
        } catch (Exception ex) {
            copiedLabel.setText("Clipboard not available.");
            copiedLabel.setForeground(Theme.COLOR_WEAK);
        }
    }

    /** Toggle between showing the password as plain text or asterisks. */
    private void onToggleShow() {
        Boolean hidden = (Boolean) passwordField.getClientProperty("hidden");
        String real    = (String) passwordField.getClientProperty("realText");
        if (real == null || real.equals("( click Generate )")) return;

        if (hidden == null || Boolean.FALSE.equals(hidden)) {
            // Currently showing -- hide it
            int len = real.length();
            StringBuilder sb = new StringBuilder(len);
            for (int i = 0; i < len; i++) sb.append('*');
            passwordField.setText(sb.toString());
            passwordField.putClientProperty("hidden", Boolean.TRUE);
            btnToggleShow.setText("Show");
        } else {
            // Currently hidden -- show it
            passwordField.setText(real);
            passwordField.putClientProperty("hidden", Boolean.FALSE);
            btnToggleShow.setText("Hide");
        }
    }

    /** Reset everything to defaults. FR4 Clear Display. */
    private void onReset() {
        lengthSlider.setValue(PasswordValidator.DEFAULT_LENGTH);
        lengthField.setText(String.valueOf(PasswordValidator.DEFAULT_LENGTH));
        cbUpper.setSelected(true);
        cbLower.setSelected(true);
        cbDigits.setSelected(true);
        cbSpecial.setSelected(true);
        cbExclude.setSelected(false);
        passwordField.setText("( click Generate )");
        passwordField.putClientProperty("realText", null);
        passwordField.putClientProperty("hidden", Boolean.FALSE);
        passwordField.setBorder(BorderFactory.createLineBorder(
                Theme.current().inputBorder, 2));
        strengthBar.setValue(0);
        strengthLabel.setText("--");
        strengthLabel.setForeground(Theme.current().textSecondary);
        breachLabel.setText("  ");
        validationLabel.setText(" ");
        copiedLabel.setText(" ");
        btnToggleShow.setText("Show/Hide");
    }

    /** Toggle dark / light theme. */
    private void onToggleTheme() {
        if (Theme.isDark()) {
            Theme.setCurrent(Theme.LIGHT);
            btnThemeToggle.setText("Dark Mode");
        } else {
            Theme.setCurrent(Theme.DARK);
            btnThemeToggle.setText("Light Mode");
        }
        applyTheme();
        repaint();
        revalidate();
    }

    // ================================================================== //
    // BREACH CHECKER -- SwingWorker (runs off EDT)                       //
    // ================================================================== //

    private class BreachWorker extends SwingWorker<BreachChecker.BreachResult, Void> {
        private String password;
        private final int     length;
        private final boolean useUpper, useLower, useDigits, useSpecial, exclude;
        private final StrengthMeter.StrengthResult strength;
        private int attempt = 0;
        private static final int MAX_ATTEMPTS = 5;

        BreachWorker(String password, int length,
                     boolean useUpper, boolean useLower,
                     boolean useDigits, boolean useSpecial, boolean exclude,
                     StrengthMeter.StrengthResult strength) {
            this.password   = password;
            this.length     = length;
            this.useUpper   = useUpper;
            this.useLower   = useLower;
            this.useDigits  = useDigits;
            this.useSpecial = useSpecial;
            this.exclude    = exclude;
            this.strength   = strength;
        }

        @Override
        protected BreachChecker.BreachResult doInBackground() {
            BreachChecker.BreachResult result;
            for (attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
                result = BreachChecker.check(password);
                if (result.status != BreachChecker.Status.FOUND) {
                    return result; // SAFE or OFFLINE
                }
                // Still found -- regenerate and retry
                if (attempt < MAX_ATTEMPTS) {
                    password = PasswordGenerator.generate(
                            length, useUpper, useLower, useDigits,
                            useSpecial, exclude);
                }
            }
            return BreachChecker.check(password);
        }

        @Override
        protected void done() {
            try {
                BreachChecker.BreachResult result = get();

                // If password was regenerated, update the display
                if (attempt > 1) {
                    displayPassword(password);
                    if (!history.isEmpty()) history.pop();
                    addToHistory(password);
                    int poolSize = PasswordGenerator.getPoolSize(
                            useUpper, useLower, useDigits, useSpecial, exclude);
                    StrengthMeter.StrengthResult sr =
                            StrengthMeter.evaluate(length, poolSize);
                    animateStrengthBar(sr);
                    passwordField.setBorder(BorderFactory.createLineBorder(
                            Theme.strengthColor(sr.rating), 2));
                }

                // Update breach status label
                switch (result.status) {
                    case SAFE:
                        breachLabel.setText(
                                "[OK] Safe -- not found in known breach databases.");
                        breachLabel.setForeground(Theme.COLOR_SAFE);
                        break;
                    case FOUND:
                        breachLabel.setText(
                                "[!] Found in breach data after "
                                + MAX_ATTEMPTS + " attempts. Try regenerating.");
                        breachLabel.setForeground(Theme.COLOR_BREACH);
                        break;
                    case OFFLINE:
                        breachLabel.setText(
                                "[~] Offline -- breach check skipped. Generated locally.");
                        breachLabel.setForeground(Theme.COLOR_OFFLINE);
                        break;
                }
            } catch (Exception e) {
                breachLabel.setText("[~] Offline -- breach check skipped.");
                breachLabel.setForeground(Theme.COLOR_OFFLINE);
            }
        }
    }

    // ================================================================== //
    // STRENGTH BAR ANIMATION (javax.swing.Timer)                          //
    // ================================================================== //

    private void animateStrengthBar(StrengthMeter.StrengthResult result) {
        strengthBarTarget = result.rating.progressValue;
        strengthBarColor  = Theme.strengthColor(result.rating);
        strengthLabel.setText(result.displayText);
        strengthLabel.setForeground(strengthBarColor);

        if (strengthAnimTimer != null && strengthAnimTimer.isRunning()) {
            strengthAnimTimer.stop();
        }
        strengthAnimTimer = new Timer(12, e -> {
            int cur = strengthBar.getValue();
            if (cur < strengthBarTarget) {
                strengthBar.setValue(Math.min(cur + 3, strengthBarTarget));
            } else if (cur > strengthBarTarget) {
                strengthBar.setValue(Math.max(cur - 3, strengthBarTarget));
            } else {
                ((Timer) e.getSource()).stop();
            }
            strengthBar.setForeground(strengthBarColor);
        });
        strengthAnimTimer.start();
    }

    /** Live strength update as user changes length/options (no generation). */
    private void updateStrengthLive() {
        PasswordValidator.ValidationResult lenResult =
                PasswordValidator.validateLengthInput(lengthField.getText());
        if (!lenResult.isValid) return;
        boolean anySelected = cbUpper.isSelected() || cbLower.isSelected()
                || cbDigits.isSelected() || cbSpecial.isSelected();
        if (!anySelected) return;
        int poolSize = PasswordGenerator.getPoolSize(
                cbUpper.isSelected(), cbLower.isSelected(),
                cbDigits.isSelected(), cbSpecial.isSelected(),
                cbExclude.isSelected());
        StrengthMeter.StrengthResult sr =
                StrengthMeter.evaluate(lenResult.length, poolSize);
        animateStrengthBar(sr);
    }

    // ================================================================== //
    // SESSION HISTORY                                                      //
    // ================================================================== //

    private void addToHistory(String password) {
        history.push(password);
        if (history.size() > HISTORY_MAX) history.pollLast();
        historyModel.clear();
        int i = 1;
        for (String p : history) {
            historyModel.addElement(i++ + ".  " + p);
        }
    }

    // ================================================================== //
    // THEME APPLICATION                                                    //
    // ================================================================== //

    private void applyTheme() {
        Theme t = Theme.current();
        mainPanel.setBackground(t.background);
        applyToAllComponents(mainPanel, t);
        if (lengthSlider != null) lengthSlider.setForeground(t.textSecondary);
        if (historyList  != null) {
            historyList.setForeground(t.textPrimary);
            historyList.setBackground(t.historyBg);
        }
        if (btnThemeToggle != null) {
            btnThemeToggle.setText(Theme.isDark() ? "Light Mode" : "Dark Mode");
        }
    }

    private void applyToAllComponents(Container container, Theme t) {
        for (Component c : container.getComponents()) {
            if (c instanceof JLabel) {
                JLabel lbl = (JLabel) c;
                if (lbl == strengthLabel || lbl == breachLabel
                        || lbl == validationLabel || lbl == copiedLabel) {
                    continue; // status labels keep their own colours
                }
                lbl.setForeground(t.textPrimary);
            } else if (c instanceof JCheckBox) {
                JCheckBox cb = (JCheckBox) c;
                cb.setForeground(t.textPrimary);
                cb.setBackground(t.cardBg);
            } else if (c instanceof JTextField && c != passwordField) {
                styleTextField((JTextField) c);
            } else if (c instanceof RoundedButton) {
                ((RoundedButton) c).repaint();
            }
            if (c instanceof Container) {
                applyToAllComponents((Container) c, t);
            }
        }
    }

    // ================================================================== //
    // HELPERS                                                              //
    // ================================================================== //

    private void syncSliderFromField() {
        PasswordValidator.ValidationResult r =
                PasswordValidator.validateLengthInput(lengthField.getText());
        if (r.isValid) {
            lengthSlider.setValue(r.length);
            clearValidation();
            updateStrengthLive();
        } else {
            showValidation(r.message);
        }
    }

    private void showValidation(String msg) {
        validationLabel.setText(msg);
        validationLabel.setForeground(Theme.COLOR_WEAK);
    }

    private void clearValidation() {
        validationLabel.setText(" ");
    }

    private JLabel styledLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_LABEL_BOLD);
        l.setForeground(Theme.current().textPrimary);
        return l;
    }

    private JCheckBox styledCheckbox(String text, boolean selected) {
        JCheckBox cb = new JCheckBox(text, selected);
        cb.setFont(Theme.FONT_LABEL);
        cb.setForeground(Theme.current().textPrimary);
        cb.setBackground(Theme.current().cardBg);
        cb.setOpaque(false);
        cb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return cb;
    }

    private void styleTextField(JTextField tf) {
        Theme t = Theme.current();
        tf.setBackground(t.inputBg);
        tf.setForeground(t.inputText);
        tf.setCaretColor(t.accent);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(t.inputBorder, 1),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
    }

    /**
     * Creates a rounded card panel with a coloured title label.
     */
    private JPanel createCard(String title) {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                Theme t = Theme.current();
                g2.setColor(t.cardBg);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(t.cardBorder);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.FONT_LABEL_BOLD);
        titleLabel.setForeground(Theme.current().accent);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        card.add(titleLabel);

        return card;
    }

    // ================================================================== //
    // INNER CLASS: Rounded Button with hover / pressed colour effects     //
    // ================================================================== //
    private static class RoundedButton extends JButton {
        private boolean gradient = false;
        private boolean hovered  = false;
        private boolean pressed  = false;

        RoundedButton(String text) {
            super(text);
            setFont(Theme.FONT_BUTTON);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true;  repaint(); }
                @Override public void mouseExited (MouseEvent e) { hovered = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { pressed = true;  repaint(); }
                @Override public void mouseReleased(MouseEvent e){ pressed = false; repaint(); }
            });
        }

        void setGradient(boolean g) { this.gradient = g; }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Theme t = Theme.current();
            int w = getWidth(), h = getHeight();

            if (pressed) {
                g2.setColor(t.btnPressed);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            } else if (hovered) {
                g2.setColor(t.btnHover);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            } else if (gradient) {
                GradientPaint gp = new GradientPaint(0, 0, t.btnGradStart,
                        w, h, t.btnGradEnd);
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            } else {
                g2.setColor(t.accent);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            }

            // Border
            g2.setColor(t.accentDark);
            g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);

            // Text
            g2.setFont(getFont());
            g2.setColor(t.btnText);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (w - fm.stringWidth(getText())) / 2;
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(getText(), tx, ty);
            g2.dispose();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(Math.max(d.width + 20, d.width), Math.max(d.height, 34));
        }
    }

    // ================================================================== //
    // INNER CLASS: History List Cell Renderer                             //
    // ================================================================== //
    private static class HistoryCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            JLabel lbl = (JLabel) super.getListCellRendererComponent(
                    list, value, index, isSelected, cellHasFocus);
            Theme t = Theme.current();
            lbl.setFont(Theme.FONT_PASSWORD.deriveFont(13f));
            lbl.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
            if (isSelected) {
                lbl.setBackground(t.accent);
                lbl.setForeground(t.btnText);
            } else {
                lbl.setBackground(t.historyBg);
                lbl.setForeground(t.textPrimary);
            }
            return lbl;
        }
    }
}
