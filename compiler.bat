@echo off
setlocal
cd /d "%~dp0"
set "OUTILS=%~dp0outils"
if not exist "%OUTILS%" mkdir "%OUTILS%"

if not exist "%OUTILS%\gradle-8.10.2\bin\gradle.bat" (
  echo Telechargement de Gradle 8.10.2...
  curl -fL -o "%OUTILS%\gradle.zip" https://services.gradle.org/distributions/gradle-8.10.2-bin.zip || goto echec
  curl -fsSL -o "%OUTILS%\gradle.sha256" https://services.gradle.org/distributions/gradle-8.10.2-bin.zip.sha256 || goto echec
  certutil -hashfile "%OUTILS%\gradle.zip" SHA256 | findstr /i /g:"%OUTILS%\gradle.sha256" >nul || goto echec
  tar -xf "%OUTILS%\gradle.zip" -C "%OUTILS%" || goto echec
)

dir /b /ad "%OUTILS%\jdk-21*" >nul 2>&1
if errorlevel 1 (
  echo Telechargement de Java 21 Temurin...
  curl -fL -o "%OUTILS%\jdk.zip" https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse || goto echec
  tar -xf "%OUTILS%\jdk.zip" -C "%OUTILS%" || goto echec
)
for /d %%J in ("%OUTILS%\jdk-21*") do set "JAVA_HOME=%%J"

echo Compilation en cours, plusieurs minutes la premiere fois...
call "%OUTILS%\gradle-8.10.2\bin\gradle.bat" build --no-daemon > compilation.log 2>&1
if errorlevel 1 goto echec

set "COPIE="
for /d %%D in ("%APPDATA%\.minecraft\versions\Survie Optim*_copy_1") do (
  if not exist "%%D\mods" mkdir "%%D\mods"
  copy /y "build\libs\mod-katana-0.1.0.jar" "%%D\mods\" >nul && set "COPIE=1"
  if not exist "%%D\mods\fabric-api*.jar" echo ATTENTION : ajoute Fabric API au mod-pack.
)
if defined COPIE (echo Termine. Le mod est dans ta copie Survie Optimisee.) else (echo Compile. Le fichier est dans build\libs.)
pause
exit /b 0

:echec
echo La compilation a echoue. Reviens dans la conversation et dis-le moi.
pause
exit /b 1
