# 🔐 Password Generator v2

A **secure, feature-rich password generator** built with Java Swing for a Semester Minor Project.

## ✨ Features

- **Cryptographically secure** passwords using `java.security.SecureRandom`
- **Strength meter** with live entropy calculation (Weak / Medium / Strong / Very Strong)
- **Have I Been Pwned** breach check (k-anonymity — password never leaves your device)
- **Dark & Light theme** toggle with gradient UI and Java2D graphics
- **Session history** — last 5 passwords in memory only (never saved to disk)
- Copy to clipboard, Show/Hide password toggle, Reset button
- Exclude confusing characters (O, 0, l, 1, I)
- Runs fully **offline** — breach check is skipped gracefully if no internet

## 🧭 Main Window Guide

The screenshots show the app's main password-generation window:

- **Password Length** — Set a length from 4 to 64 characters with the slider or its number field.
- **Character options** — Choose uppercase letters, lowercase letters, numbers, and special characters. The generator includes at least one character from each selected category.
- **Exclude confusing characters** — Omits `O`, `0`, `l`, `1`, and `I` to make passwords easier to read.
- **Generate** — Creates a password using the selected length and character options.
- **Copy** — Copies the generated password to the clipboard.
- **Hide / Show** — Hides or reveals the generated password.
- **Reset** — Restores the controls and display to their initial state.
- **Strength** — Shows an estimated strength level and entropy in bits for the generated password.
- **Breach status** — Reports whether the password was found in known breach data. The check uses Have I Been Pwned's k-anonymity method; the full password is not sent. If offline, generation still works and the breach check is skipped.
- **Session History** — Displays up to the last five generated passwords for the current session only; history is not saved and is cleared when the app closes.
- **Light Mode / Dark Mode** — Switches the appearance of the window.
- **Install** — In the Windows package, installs the app for the current user and creates a desktop shortcut.

## 🖼️ Screenshots

The generated passwords and session-history entries are redacted in these screenshots for privacy.

![Password Generator main window](screenshots/password-generator-window.png)

![Password Generator showing a longer password and session history](screenshots/password-generator-history.png)

## 🖥️ Requirements

- To run the JAR or compile from source: **JDK 11 or above**
- To build the Windows package: **Windows and JDK 17 or newer**
- The installed Windows package includes Java and does not require a separate JDK

## 📦 Build a Windows package to install on another PC

On a Windows build PC with **JDK 17 or newer** installed, run:

```powershell
powershell -ExecutionPolicy Bypass -File .\build_installer.ps1
```

The script compiles the app, bundles a Java runtime, and creates
`dist\PasswordGeneratorV2-Windows-<timestamp>.zip`. Send that ZIP to the other Windows PC
(for example, using a USB drive or file-sharing service). On that PC:

1. Extract the ZIP.
2. Open the extracted folder and double-click `Install.bat`.
3. Launch the app from the desktop shortcut.

The packaged app also has an **Install** button in its top-right corner, which
installs the app for the current user and creates the desktop shortcut.

The installed app does not require Java to be installed separately. It is
installed for the current Windows user under `%LOCALAPPDATA%\Programs`.
This package is Windows-only; build it on Windows for Windows PCs.

## 🚀 How to Run

### Option 1 — Run the JAR directly (easiest)
```
java -jar PasswordGeneratorV2.jar
```

### Option 2 — Double-click `run.bat` (Windows)

### Option 3 — Compile from source
```bat
compile2.bat
java -jar PasswordGeneratorV2.jar
```

## 📁 Project Structure

```
PasswordGeneratorV2/
├── src/
│   ├── Main.java               # Entry point
│   ├── MainFrame.java          # Swing UI (DFD 4.0)
│   ├── PasswordGenerator.java  # Generation logic (DFD 3.1-3.3)
│   ├── PasswordValidator.java  # Input validation (DFD 1.0, 2.0)
│   ├── BreachChecker.java      # HIBP API integration
│   ├── StrengthMeter.java      # Entropy calculator
│   └── Theme.java              # Colour constants
├── PasswordGeneratorV2.jar     # Ready-to-run JAR
├── compile2.bat                # Compile script
├── build_jar.bat               # Build JAR script
├── build_installer.ps1         # Build transferable Windows package
├── Install.bat                 # Install package on Windows
├── run.bat                     # Run script
└── README.md
```

## 🔒 Privacy & Security

- Uses **k-anonymity**: only the first 5 characters of the SHA-1 hash are sent to the HIBP API
- The full password **never** leaves your device
- Passwords are **never** logged, printed, or saved to disk
- Session history is cleared when the app closes

## 📚 SRS Mapping

| Requirement | Class |
|-------------|-------|
| FR1 - Length Input | `PasswordValidator` |
| FR2 - Generate Password | `PasswordGenerator` |
| FR3 - Character Mix | `PasswordGenerator` |
| FR4 - Clear Display | `MainFrame.onReset()` |
| FR5 - Simple Operation | `Main`, `MainFrame` |

## 👨‍💻 Built With

- Java 17 + Java Swing
- `java.security.SecureRandom`
- `java.net.http.HttpClient` (JDK 11+)
- Nimbus Look and Feel
- Have I Been Pwned API (free, no key needed)

## Project Contributors

- Priyanshi Srivastava — [p34-wev](https://github.com/p34-wev)
- Nandini Upadhyay — [nandinupadhyay](https://github.com/nandinupadhyay)

## Project Objective

This BCA minor project applies Java programming to a practical desktop application and provides experience with Swing GUI development, event handling, and application logic.

## Learning Outcomes

- Java programming fundamentals
- Creating graphical interfaces with Java Swing
- Handling user interactions and events
- Developing desktop applications collaboratively
