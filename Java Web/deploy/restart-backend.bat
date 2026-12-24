@echo off
REM ============================================================
REM  Restart (or start) Spring Boot backend on 8080.
REM  Loads Alipay sandbox env first, so ALIPAY_ENABLED / keys
REM  are injected into the new JVM process.
REM  Usage: deploy\restart-backend.bat   (or run from start.bat)
REM ============================================================
call "%~dp0alipay-env.bat"
cd /d "%~dp0..\movie-ticket-backend"
set "JAVA_HOME=D:\DevTools\jdk17"
call "D:\DevTools\maven\bin\mvn.cmd" -B spring-boot:run
