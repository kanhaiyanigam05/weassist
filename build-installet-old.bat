@echo off
REM ================================
REM Build MSI installer with system JRE
REM ================================
set JAVA_HOME="C:\Program Files\Java\jdk-23"

echo Creating MSI installer...
jpackage ^
  --type msi ^
  --name ChatApp ^
  --input target ^
  --main-jar ChatApp-1.0.jar ^
  --main-class egss.chatapp.Main ^
  --icon src\main\resources\images\icon.ico ^
  --win-menu ^
  --win-shortcut ^
  --win-dir-chooser ^
  --java-options "-Xmx512m" ^
  --java-options "--module-path C:\Program Files\Java\javafx-sdk-24.0.2\lib" ^
  --java-options "--add-modules javafx.controls,javafx.fxml"

echo Installer build complete!
pause