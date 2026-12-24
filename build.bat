@echo off
cd /d "%~dp0"
call gradlew.bat build > build-log.txt 2>&1
if errorlevel 1 (
  echo FEHLER - schick Claude die Datei build-log.txt
) else (
  echo FERTIG - die Mod liegt in build\libs
)
pause
