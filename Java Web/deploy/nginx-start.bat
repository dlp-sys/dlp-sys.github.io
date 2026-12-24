@echo off
REM Start Nginx (Windows), listen on port 80
cd /d D:\DevTools\nginx
start "" nginx.exe
echo Nginx started: http://127.0.0.1
