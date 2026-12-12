# airpay (Grow Fly Aviator) - Master Project Structure

## 1. Hosting & Database
- GitHub Repo: https://github.com/khan-88-del/Freefire
- Render Live URL: https://grow-fly.onrender.com
- Backend: Python Flask (`main.py`, `requirements.txt`, `static/plane1..3.png`) on Render.com (`gunicorn main:app`)
- Firebase DB: `grow-98676` (Embedded split-key auth in `main.py`)
- Admin Panel: https://grow-fly.onrender.com/admin (Default password: `admin123`)

## 2. Backend API Endpoints (`main.py`)
- `GET /api/aviator/state` -> Real-time round phase (`WAITING` 25s / `FLYING` / `CRASHED`), multiplier, target crash, auto-bot status, and last 10 rounds record
- `POST /admin/aviator-control` -> Red `URGENT STOP / CRASH NOW` button, 25s next-match crash presets (`1.00`, `1.56`, `3.57`, `4.50`), custom crash, and non-repeating Auto-Bot toggle
- `GET /api/config` & `GET /api/user/<uid>` -> 2s live sync for user balance, block status, and Slot One title

## 3. Android App Structure (`com.airpay.app`)
- `SplashActivity.kt` -> 4.5s timer, 9:16 `splash_bg.png`, thick yellow progress bar, routes to `LoginActivity`
- `LoginActivity.kt` -> Login & Registration connected to `https://grow-fly.onrender.com`
- `MainActivity.kt` + `LiquidEngineView.kt` -> Slot One only + 2s live sync + responsive DP UI
- `WebGameActivity.kt` -> Loads `file:///android_asset/slot1.html` in-app (with `plane1..3.png`), single `JOIN` button, zero external browser, syncs live with `https://grow-fly.onrender.com/api/aviator/state`
- CI/CD: `.github/workflows/build.yml` (Google Maven mirror + Gradle cache)
