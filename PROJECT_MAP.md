# airpay (Grow Fly Aviator) - Master Project Structure

## 1. Hosting & Database
- GitHub Repo: https://github.com/khan-88-del/Freefire
- Render Live URL: https://grow-fly.onrender.com
- Backend: Python Flask (`main.py`, `requirements.txt`, `static/plane1..3.png`) on Render.com (`gunicorn main:app`)
- Firebase DB: `grow-98676` (Embedded split-key auth in `main.py`)
- Admin Panel: https://grow-fly.onrender.com/admin (Default password: `admin123`)

## 2. Backend API Endpoints (`main.py`)
- `GET /api/aviator/state` -> Real-time round phase (`WAITING` 25s / `FLYING` / `CRASHED`), multiplier, target crash, auto-bot status, and last 10 rounds record
- `POST /api/aviator/bet` -> `{uid, amount}` (Min 10 coins, deducts from user balance, returns `Insufficient coins` if low)
- `POST /api/aviator/cashout` -> `{uid, bet, multiplier}` (Credits `round(bet * multiplier)` coins on live cashout)
- `POST /admin/aviator-control` -> Red `URGENT STOP / CRASH NOW` button, 25s next-match crash presets (`1.00`, `1.56`, `3.57`, `4.50`), custom crash, and non-repeating Auto-Bot toggle
- `GET /api/config` & `GET /api/user/<uid>` -> 2s live sync for user balance, block status, and Slot One title
- `POST /api/register` & `POST /api/login` -> Auth endpoints

## 3. Android App Structure (`com.airpay.app`)
- `SplashActivity.kt` -> 4.5s timer, 9:16 `splash_bg.png`, thick yellow progress bar, routes to `LoginActivity`
- `LoginActivity.kt` -> Login & Registration connected to `https://grow-fly.onrender.com`
- `MainActivity.kt` + `LiquidEngineView.kt` -> Slot One only + 2s live sync + responsive DP UI
- `WebGameActivity.kt` -> Status-bar safe (`fitsSystemWindows`) in-app WebView loading `file:///android_asset/slot1.html?uid=...&bal=...`
- `assets/slot1.html` -> Total Coins header, `Minimum betting 10`, last 10 rounds strip, taller canvas with crisp scale numbers, and 2 stacked long green bet tiles with `+10`/`+50`/`MAX`/custom input, `Insufficient coins` red error, live cashout, and crash deduction
- CI/CD: `.github/workflows/build.yml` (Google Maven mirror + Gradle cache)
