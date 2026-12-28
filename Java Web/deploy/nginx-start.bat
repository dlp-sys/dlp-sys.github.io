@echo off
REM Start Nginx (Windows), listen on port 80
tasklist /FI "IMAGENAME eq nginx.exe" | findstr /I "nginx.exe" >nul
if %errorlevel%==0 (
  echo Nginx already running: http://127.0.0.1
  goto END
)
netstat -ano | findstr /R /C:":80[[:space:]]" | findstr "LISTENING" >nul
if not errorlevel 1 (
  echo [ERROR] Port 80 is occupied by another process; Nginx cannot start:
  netstat -ano | findstr /R /C:":80[[:space:]]" | findstr "LISTENING"
  echo        Stop the occupying process ^(e.g. FastGithub^), then try again.
  exit /b 1
)
cd /d D:\DevTools\nginx
start "" nginx.exe
echo Nginx started: http://127.0.0.1
:END
