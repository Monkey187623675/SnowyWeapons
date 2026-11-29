@echo off
REM Builds target\SnowyWeapons.jar (needs Java 21 + Maven installed)
call mvn -q clean package && echo Done: target\SnowyWeapons.jar
pause
