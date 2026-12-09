@echo off
cd /d C:\Users\HP\Desktop\SEMESTERPROJECT\PasswordGeneratorV2
mkdir out 2>nul
"C:\Program Files\Java\jdk17\bin\javac.exe" --release 11 -d out src\PasswordValidator.java src\PasswordGenerator.java src\StrengthMeter.java src\BreachChecker.java src\Theme.java src\MainFrame.java src\Main.java
echo JAVAC_EXIT=%ERRORLEVEL%
