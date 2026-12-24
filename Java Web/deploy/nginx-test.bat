@echo off
REM Validate nginx.conf syntax
cd /d D:\DevTools\nginx
nginx.exe -t
