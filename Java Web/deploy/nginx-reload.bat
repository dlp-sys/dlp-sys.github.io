@echo off
REM Test config then hot reload
cd /d D:\DevTools\nginx
nginx.exe -t
if %errorlevel%==0 (
  nginx.exe -s reload
  echo Nginx reloaded
) else (
  echo Config test FAILED, reload aborted
  exit /b 1
)
