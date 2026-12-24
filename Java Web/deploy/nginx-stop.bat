@echo off
REM Gracefully stop Nginx
cd /d D:\DevTools\nginx
nginx.exe -s quit
echo Nginx stopped
