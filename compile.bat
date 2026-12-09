@echo off
mkdir out 2>nul
javac --release 11 -d out ^
  src\PasswordValidator.java ^
  src\PasswordGenerator.java ^
  src\StrengthMeter.java ^
  src\BreachChecker.java ^
  src\Theme.java ^
  src\MainFrame.java ^
  src\Main.java 1> compile_log.txt 2> compile_err.txt
if %ERRORLEVEL%==0 (
    echo COMPILE SUCCESS >> compile_log.txt
) else (
    echo COMPILE FAILED >> compile_log.txt
)
