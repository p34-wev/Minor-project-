@echo off
set BASE=C:\Users\HP\Desktop\SEMESTERPROJECT\PasswordGeneratorV2

REM Step 1: Compile
call %BASE%\compile2.bat

REM Step 2: Build JAR
"C:\Program Files\Java\jdk17\bin\jar.exe" cfm %BASE%\PasswordGeneratorV2.jar %BASE%\MANIFEST.MF -C %BASE%\out . >> %BASE%\errout.txt 2>&1
echo JAR_EXITCODE=%ERRORLEVEL% >> %BASE%\errout.txt

if exist %BASE%\PasswordGeneratorV2.jar (
    echo.
    echo JAR built successfully: PasswordGeneratorV2.jar
    echo Run with:  java -jar PasswordGeneratorV2.jar
) else (
    echo JAR build failed. Check errout.txt
)
