# airpay (Grow Fly Aviator) - Master Project Structure

## 1. Hosting & Database
- GitHub Repo: https://github.com/khan-88-del/Freefire
- Render Live URL: https://grow-fly.onrender.com
- Backend: Python Flask (`main.py`, `requirements.txt`, `serviceAccountKey.json`) on Render.com (`gunicorn main:app`)
- Firebase DB: `grow-98676` (Auto-detects US or Singapore region)
- Admin Panel: https://grow-fly.onrender.com/admin (Default password: `admin123`)

## 2. Backend API Endpoints (`main.py`)
- `GET /api/config` -> Returns `slot1_name`, `slot1_url`, `slot2_name`, `slot2_url`, `notice`, `maintenance`
- `POST /api/register` -> `{name, email, phone, password}` (6-digit password)
- `POST /api/login` -> `{identifier, password}` (Email or 10-digit phone + 6-digit password)

## 3. Android App Structure (`com.airpay.app`)
- `SplashActivity.kt` + `activity_splash.xml` -> 4.5s timer, 9:16 `splash_bg.png`, thick yellow progress bar (`yellow_progress.xml`)
- `LoginActivity.kt` + `activity_login.xml` -> Connected to `https://grow-fly.onrender.com` for Login & Register
- `MainActivity.kt` + `LiquidEngineView.kt` -> Syncs live config from `/api/config` & runs 4 Smoked Optical Glass effects
- `WebGameActivity.kt` -> Full-screen WebView launcher for Slot 1 & Slot 2 URLs set via Admin Panel
- Icons: `mipmap-*/ic_launcher.png` (GROW FLY logo)
- CI/CD: `.github/workflows/build.yml` (Auto builds `app-debug.apk` on push)
