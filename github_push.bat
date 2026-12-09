@echo off
set BASE=C:\Users\HP\Desktop\SEMESTERPROJECT\PasswordGeneratorV2

echo ================================================
echo   Password Generator v2 - GitHub Push Script
echo ================================================
echo.

REM Move to project folder
cd /d %BASE%

REM Initialize git repo (if not already)
git init

REM Set your details (CHANGE THESE)
git config user.name  "YourName"
git config user.email "youremail@example.com"

REM Stage all files
git add .

REM First commit
git commit -m "Initial commit: Password Generator v2 with HIBP breach check"

echo.
echo ================================================
echo  Now do these 2 steps MANUALLY:
echo.
echo  1. Go to https://github.com/new
echo     Create a NEW repository named: PasswordGeneratorV2
echo     Keep it PUBLIC, do NOT add README (we have one)
echo.
echo  2. Come back here and run:
echo     git remote add origin https://github.com/YOURUSERNAME/PasswordGeneratorV2.git
echo     git branch -M main
echo     git push -u origin main
echo ================================================
pause
