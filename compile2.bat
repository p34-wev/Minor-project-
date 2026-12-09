@echo off
set BASE=C:\Users\HP\Desktop\SEMESTERPROJECT\PasswordGeneratorV2
mkdir %BASE%\out 2>nul
"C:\Program Files\Java\jdk17\bin\javac.exe" --release 11 -encoding UTF-8 -d %BASE%\out ^
  %BASE%\src\PasswordValidator.java ^
  %BASE%\src\PasswordGenerator.java ^
  %BASE%\src\StrengthMeter.java ^
  %BASE%\src\BreachChecker.java ^
  %BASE%\src\Theme.java ^
  %BASE%\src\MainFrame.java ^
  %BASE%\src\Main.java ^
  > %BASE%\errout.txt 2>&1
echo JAVAC_EXITCODE=%ERRORLEVEL% >> %BASE%\errout.txt
