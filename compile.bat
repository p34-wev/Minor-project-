@echo off
mkdir out 2>nul
"C:\Program Files\Java\jdk17\bin\javac.exe" --release 11 -d out src\PasswordValidator.java src\PasswordGenerator.java src\StrengthMeter.java src\BreachChecker.java src\Theme.java src\MainFrame.java src\Main.java
if errorlevel 1 (
    echo COMPILE FAILED
    exit /b 1
)
echo COMPILE SUCCESS
exit /b 0
