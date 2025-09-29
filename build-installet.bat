@echo off
REM ================================
REM Build custom runtime image
REM ================================
set JAVA_HOME="C:\Program Files\Java\jdk-21"
set JAVAFX_HOME="C:\Program Files\Java\javafx-sdk-21.0.8"

echo Creating custom runtime...
jlink ^
  --module-path %JAVA_HOME%\jmods;%JAVAFX_HOME%\lib ^
  --add-modules java.base,java.compiler,java.datatransfer,java.desktop,java.instrument,java.logging,java.management,java.management.rmi,java.naming,java.net.http,java.prefs,java.rmi,java.scripting,java.security.jgss,java.security.sasl,java.smartcardio,java.sql,java.sql.rowset,java.transaction.xa,java.xml,java.xml.crypto,javafx.base,javafx.controls,javafx.fxml,javafx.graphics,javafx.media,javafx.swing,javafx.web ^
  --output runtime ^
  --compress=2 ^
  --strip-debug

REM ================================
REM Build MSI installer with jpackage
REM ================================
echo Creating MSI installer...
jpackage ^
  --type msi ^
  --name ChatApp ^
  --input target ^
  --main-jar ChatApp-1.0.jar ^
  --main-class egss.chatapp.Main ^
  --icon src\main\resources\images\icon.ico ^
  --runtime-image runtime ^
  --win-menu ^
  --win-shortcut ^
  --win-dir-chooser

echo Installer build complete!
pause