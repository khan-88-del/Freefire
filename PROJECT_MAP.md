# airpay (Grow Fly Aviator) - Master Project Structure

## 1. Hosting & Database
- GitHub Repo: https://github.com/khan-88-del/Freefire
- Render Live URL: https://grow-fly.onrender.com
- Backend: Python Flask (`main.py`, `requirements.txt`, `static/plane1..3.png`) on Render.com (`gunicorn main:app`)
- Firebase DB: `grow-98676` (Embedded split-key auth in `main.py`)
- Admin Panel: https://grow-fly.onrender.com/admin (Default password: `admin123`)

## 2. Smart Aviator Engine & Rules (`main.py`)
- **4-Tier Bet-Size Detector:** `<=10` coins → up to `20.00x`; `<=100` coins → up to `16.00x`; `<1000` (and `<=5000`) → max `10.00x`; `>5000` coins (all users combined) → House Cap Lock (`<= 5.00x`).
- **Zero-Repeat Unique Bot:** Checks last 25 rounds so no decimal crash multiplier ever repeats.
- **16-Second Touch/Scroll Activity Fail-Safe:** Admin dashboard listens to `touchstart`, `touchmove`, `scroll`, `click`, `mousemove`, and `keydown` via `POST /api/admin/heartbeat`, resetting the 16s countdown on interaction; if admin closes the page or has zero activity for 16s, Auto-Bot turns back ON automatically.
- **User Profit % & Ban System:** Tracks `total_bet` and `total_won` per user, displays Profit % in Admin Panel, and triggers instant `"Your account has been suspended"` modal in game & login.

## 3. Android App Structure (`com.airpay.app`)
- `SplashActivity.kt` -> 4.5s timer, 9:16 `splash_bg.png`, thick yellow progress bar, routes to `LoginActivity`
- `LoginActivity.kt` -> Login & Registration with `"Your account has been suspended"` alert on banned users
- `MainActivity.kt` + `LiquidEngineView.kt` -> Clean single **Slot One** launcher card (all extra liquid glass buttons removed) + 2s live sync + instant suspend modal
- `WebGameActivity.kt` + `assets/slot1.html` -> Status-bar safe in-app Aviator game with 2 stacked long green bet tiles, `Insufficient coins` red warning, live `Math.exp(0.06 * t)` cashout, and instant suspend overlay
- CI/CD: `.github/workflows/build.yml` (Google Maven mirror + Gradle cache)

## 4. Public UX & Auth Privacy
- Wrong password or unknown user returns generic `Account not found`.
- All admin references removed from Android client messages.
- Betting buttons show only live growing coin payout (`CASH OUT X COINS`) without extra status clutter (only `Insufficient coins` in red when balance is low).
