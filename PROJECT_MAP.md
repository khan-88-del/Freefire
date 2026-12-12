# airpay (Grow Fly Aviator) - Master Project Structure

## 1. Hosting & Database
- GitHub Repo: https://github.com/khan-88-del/Freefire
- Render Live URL: https://grow-fly.onrender.com
- Backend: Python Flask (`main.py`, `requirements.txt`, `static/plane1..3.png`) on Render.com (`gunicorn main:app`)
- Firebase DB: `grow-98676` (Embedded split-key auth in `main.py`)
- Admin Panel: https://grow-fly.onrender.com/admin (Default password: `admin123`)

## 2. Authentic Aviator Mathematical Model (`main.py`)
- **97% RTP / 3% House Edge:** `R = secrets.randbelow(10**9) / 10**9`, `raw = 0.97 / (1.0 - R)`, `crash_point = 1.00` if `< 1.0` else `floor(raw * 100) / 100` (capped at `100.00x`, never sent to clients before crash).
- **Exponential Progression:** `round(math.exp(0.06 * t), 2)` synced between server `phase_start` and frontend `requestAnimationFrame`.
- **Atomic Bet & Cashout:** `/api/aviator/bet` deducts min 10 coins and records active bet in `active_bets/<round_id>/<uid>_<slot>`; `/api/aviator/cashout` verifies `effective_mult < crash_point` and credits `math.floor(bet * effective_mult)`.
- **House Liquidity Cap:** Configurable `MAX_ROUND_PAYOUT` in Admin Panel caps crash point if total round exposure approaches payout limit.

## 3. Android App Structure (`com.airpay.app`)
- `SplashActivity.kt` -> 4.5s timer, 9:16 `splash_bg.png`, thick yellow progress bar, routes to `LoginActivity`
- `LoginActivity.kt` -> Login & Registration connected to `https://grow-fly.onrender.com`
- `MainActivity.kt` + `LiquidEngineView.kt` -> Slot One only + 2s live sync + responsive DP UI
- `WebGameActivity.kt` + `assets/slot1.html` -> Status-bar safe (`fitsSystemWindows`) in-app Aviator game with 2 stacked long green bet tiles, `Insufficient coins` red alert, and server-synced `Math.exp(0.06 * t)` cashout
- CI/CD: `.github/workflows/build.yml` (Google Maven mirror + Gradle cache)
