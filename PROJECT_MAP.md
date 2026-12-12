# airpay (Grow Fly Aviator) - Master Project Structure

## 1. Hosting & Database
- GitHub Repo: https://github.com/khan-88-del/Freefire
- Render Live URL: https://grow-fly.onrender.com
- Backend: Python Flask (`main.py`, `requirements.txt`, `static/plane1..3.png`) on Render.com (`gunicorn main:app`)
- Firebase DB: `grow-98676` (Embedded split-key auth in `main.py`)
- Admin Panel: https://grow-fly.onrender.com/admin (Default password: `admin123`)
- Slot One Game URL: https://grow-fly.onrender.com/slot1

## 2. Backend API Endpoints (`main.py`)
- `GET /slot1` -> Renders HTML5 Canvas Aviator Crash Game (25s betting timer, 1.00x-50.00x flight, single JOIN button, last 10 rounds bar)
- `GET /api/aviator/state` -> Real-time round state, multiplier, target crash, auto-bot status, and last 10 rounds record
- `POST /admin/aviator-control` -> Instant crash now, preset crashes (`1.00`, `1.56`, `3.57`, `4.50`), custom crash, and non-repeating Auto-Bot toggle
- `GET /api/config` -> Returns `slot1_name`, `slot1_url`, `notice`
- `GET /api/user/<uid>` -> Live 2s sync endpoint returning updated user (`name`, `balance`, `blocked`) + `config`
- `POST /api/register` & `POST /api/login` -> Auth endpoints

## 3. Android App Structure (`com.airpay.app`)
- `SplashActivity.kt` -> 4.5s timer, 9:16 `splash_bg.png`, thick yellow progress bar, routes to `LoginActivity`
- `LoginActivity.kt` -> Login & Registration connected to `https://grow-fly.onrender.com`
- `MainActivity.kt` + `LiquidEngineView.kt` -> Slot 2 removed; Slot One only + 2s live sync + responsive DP UI
- `WebGameActivity.kt` -> Full-screen WebView opening `https://grow-fly.onrender.com/slot1`
- CI/CD: `.github/workflows/build.yml` (Google Maven mirror + Gradle cache)
