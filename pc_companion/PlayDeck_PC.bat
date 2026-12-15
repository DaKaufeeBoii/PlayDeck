@echo off
setlocal
cd /d "%~dp0"
where pythonw >nul 2>&1
if %errorlevel%==0 (
    start "" pythonw playdeck_pc.py
) else (
    python playdeck_pc.py
    if errorlevel 1 pause
)
