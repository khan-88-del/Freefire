# airpay (Grow Fly Aviator) - Master Project Structure

## 1. Hosting & Database
- GitHub Repo: https://github.com/khan-88-del/Freefire
- Render Live URL: https://grow-fly.onrender.com
- Backend: Python Flask (`main.py`, `requirements.txt`, `static/plane1..3.png`, `static/crash.mp3`) on Render.com (`gunicorn main:app`)
- Firebase DB: `grow-98676` (Embedded split-key auth in `main.py`)
- Admin Panel: https://grow-fly.onrender.com/admin (Password: `atif809047`)

## 2. Coin Purchase, Daily Unique Paise & Wallet System (`main.py`)
- **Packages:** `₹100 → 100 Coins`, `₹200 → 200 Coins`, `₹500 → 500 Coins`, `₹1000 → 1000 Coins`, `₹10000 → 10000 Coins`.
- **Daily Unique Random Paise (`POST /api/payment/create`):** Adds unique random paise around the selected package (e.g., `₹99.50`, `₹99.80` for `₹100`) tracked per IST day (`daily_used_amounts/<YYYY-MM-DD>`) so no two requests on the same day ever get the same decimal amount.
- **Hidden UPI ID & Non-Google-Pay UPI:** Generates fixed-amount UPI QR (`6387982416-oa1b@ibl` embedded inside QR only, never displayed as text on screen) and launches UPI chooser excluding Google Pay (`com.google.android.apps.nbu.paisa.user`).
- **Admin One-Click Credit (`POST /admin/payment-action`):** Lists all `payment_requests` searchable by Request ID, exact paise amount, Name, or `tsnuid`, with instant `✓ Add Coins` approval.

## 3. Android App Structure (`com.airpay.app`)
- `SplashActivity.kt` -> 4.5s timer, 9:16 `splash_bg.png`, thick yellow progress bar, routes to `LoginActivity`
- `LoginActivity.kt` + `activity_login.xml` -> Login & Registration (`Account not found` on wrong password/user, English password warning on registration)
- `MainActivity.kt` + `LiquidEngineView.kt` -> Clean Fintech White (`#F8FAFC`) + Deep Slate (`#0F172A`) + Electric Blue (`#2563EB`) lobby with `AIRPAY SLOT 1`, `Add Coins`, `Wallet`, `Withdraw`, `Help & Support`, and swipeable `My Profile` (`tsnuid`, Name Edit, bottom Red `LOGOUT`)
- `AddCoinsActivity.kt` -> Coin packages, 7-second `Payment Processing...` screen, fixed-rate QR generator (UPI ID hidden, Google Pay excluded), and request submission
- `WalletHistoryActivity.kt` -> Live list of user's payment requests with `PENDING • Approve in 24hr` status
- `ChatActivity.kt` -> White Material support chat with `Solved` / `Not Solved` buttons, photo attachment, timestamps, local phone persistence, and 300ms fast polling
- `WebGameActivity.kt` + `assets/slot1.html` + `assets/crash.mp3` -> Spribe Aviator UI with `crash.mp3`, 2 stacked `Bet | Auto` cards, and 400+ realistic Indian player handles in organic bursts
- CI/CD: `.github/workflows/build.yml` (Google Maven mirror + Gradle cache)
