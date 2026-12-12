# airpay (Grow Fly Aviator) - Master Project Structure

## 1. Hosting & Database
- GitHub Repo: https://github.com/khan-88-del/Freefire
- Render Live URL: https://grow-fly.onrender.com
- Backend: Python Flask (`main.py`, `requirements.txt`) on Render.com (`gunicorn main:app`)
- Firebase DB: `grow-98676` (Embedded split-key auth in `main.py`, auto-detects US/Singapore region)
- Admin Panel: https://grow-fly.onrender.com/admin (Default password: `admin123`, live user & slot controls)

## 2. Backend API Endpoints (`main.py`)
- `GET /api/config` -> Returns `slot1_name`, `slot1_url`, `slot2_name`, `slot2_url`, `notice`, `maintenance`
- `GET /api/user/<uid>` -> Live 2s sync endpoint returning updated user (`name`, `balance`, `blocked`) + `config`
- `POST /api/register` -> `{name, email, phone, password}` (Saves user to Firebase `users` node -> visible in `/admin`)
- `POST /api/login` -> `{identifier, password}` (Email or 10-digit phone + 6-digit password)

## 3. Android App Structure (`com.airpay.app`)
- `SplashActivity.kt` + `activity_splash.xml` -> 4.5s timer, 9:16 `splash_bg.png`, thick yellow progress bar, routes to `LoginActivity`
- `LoginActivity.kt` + `activity_login.xml` -> Login (Email/Phone + 6-digit PIN) & Registration toggle connected to `https://grow-fly.onrender.com`
- `MainActivity.kt` + `activity_main.xml` + `LiquidEngineView.kt` -> 2-second live background polling (`/api/user/<uid>`) for instant balance/slot updates + auto-logout if blocked + responsive DP-scaled Liquid UI
- `WebGameActivity.kt` -> Full-screen WebView launcher for Slot 1 & Slot 2 URLs set via Admin Panel
- Icons: `mipmap-*/ic_launcher.png` (GROW FLY logo)
- CI/CD: `.github/workflows/build.yml` (Auto builds `app-debug.apk` on push)
