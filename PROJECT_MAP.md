# airpay (Grow Fly Aviator) - Master Project Structure

## 1. Hosting & Database
- GitHub Repo: https://github.com/khan-88-del/Freefire
- Render Live URL: https://grow-fly.onrender.com
- Backend: Python Flask (`main.py`, `requirements.txt`, `static/plane1..3.png`, `static/crash.mp3`) on Render.com (`gunicorn main:app`)
- Firebase DB: `grow-98676` (Embedded split-key auth in `main.py`)
- Admin Panel: https://grow-fly.onrender.com/admin (Default password: `admin123`)

## 2. Smart Aviator Engine & Rules (`main.py`)
- **4-Tier Bet-Size Detector:** `<=10` coins → up to `20.00x`; `<=100` coins → up to `16.00x`; `<1000` (and `<=5000`) → max `10.00x`; `>5000` coins (all users combined) → House Cap Lock (`<= 5.00x`).
- **Zero-Repeat Unique Bot:** Checks last 25 rounds so no decimal crash multiplier ever repeats.
- **16-Second Touch/Scroll Activity Fail-Safe:** Admin dashboard listens to touch/scroll/click via `POST /api/admin/heartbeat`, resetting the 16s countdown on interaction; if admin closes the page or has zero activity for 16s, Auto-Bot turns back ON automatically.

## 3. Android App Structure (`com.airpay.app`)
- `SplashActivity.kt` -> 4.5s timer, 9:16 `splash_bg.png`, thick yellow progress bar, routes to `LoginActivity`
- `LoginActivity.kt` -> Login & Registration (`Account not found` on wrong password/user, `"Your account has been suspended"` alert on banned users)
- `MainActivity.kt` + `LiquidEngineView.kt` -> Clean single **Slot One** launcher card + 2s live sync + instant suspend modal
- `WebGameActivity.kt` + `assets/slot1.html` + `assets/crash.mp3` -> Spribe Aviator inspired UI with `crash.mp3` audio on crash, 2 stacked `Bet | Auto` cards (`100/200/500/1000` chips + identical big green `Bet` button + Auto Bet & Auto Cash Out), and live `All Bets / Previous / Top` feed featuring 400+ realistic Indian player handles (`faizan_786`, `rohit.sharma99`, `r***8`, etc.) joining in irregular organic bursts with uncommon uneven bet amounts (`10`, `15`, `25`, `35`, `75`, `125`, `220`, etc.) and live cashouts/losses
- CI/CD: `.github/workflows/build.yml` (Google Maven mirror + Gradle cache)
