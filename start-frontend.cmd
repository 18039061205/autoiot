@echo off
chcp 65001 >nul
cd /d "%~dp0autoiot_ui"

echo ============================================
echo   AutoIOT Frontend
echo ============================================
node -v
npm -v
echo.
echo Starting Vite dev server at http://localhost:5173/
echo Press Ctrl+C to stop
echo ============================================
echo.

npm run dev
