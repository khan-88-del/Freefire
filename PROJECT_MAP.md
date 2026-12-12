# airpay (Grow Fly Aviator) - Master Project Structure

## 1. Hosting & Database
- GitHub Repo: https://github.com/khan-88-del/Freefire
- Render Live URL: https://grow-fly.onrender.com
- Backend: Python Flask (`main.py`, `requirements.txt`, `static/plane1..3.png`, `static/crash.mp3`) on Render.com (`gunicorn main:app`)
- Firebase DB: `grow-98676` (Embedded split-key auth in `main.py`)
- Cloudinary Media Cloud: `jpidtomz` (`API Key: 825381144621767`) for payment screenshot storage
- Admin Panel: https://grow-fly.onrender.com/admin (Password: `atif809047`)

## 2. Coin Purchase, UTR & Cloudinary Screenshot Flow (`main.py`)
- **Packages:** `100`, `200`, `500`, `1,000`, `10,000` Coins (`POST /api/payment/create`).
- **Daily Unique Random Paise:** Generates unique decimal amounts per IST day (`daily_used_amounts/<YYYY-MM-DD>`) so no two requests on the same day share the same exact paise.
- **Proof Submission (`POST /api/payment/submit-proof`):** Accepts 12-digit UTR + mandatory payment screenshot, uploads screenshot via signed Cloudinary API (`jpidtomz`), and marks request `PENDING`.
- **Separate Approvals Button (`20ms` Live Polling) & User Coin History:** Pending payment requests are moved off the main dashboard into a dedicated top-bar `✓ Approvals` button that turns red with count whenever a new approval arrives; clicking shows User Name, Amount, Coins, TSNUID, Transaction ID, and Screenshot with instant `Accept`/`Reject` removal, and tapping any user opens their complete old-to-new coin history (`coin_history/<uid>`).

## 3. Android App Structure (`com.airpay.app`)
- `SplashActivity.kt` -> 4.5s timer, 9:16 `splash_bg.png`, thick yellow progress bar, routes to `LoginActivity`
- `LoginActivity.kt` + `activity_login.xml` -> Login & Registration (`Account not found` on wrong password/user, English password warning on registration)
- `MainActivity.kt` + `LiquidEngineView.kt` -> Deep Midnight-Navy (`#0B0F1A`) gaming lobby matching `337265.jpg` (`AIRPAY SLOT 1`, blue-to-purple `PLAY NOW >`, `Add Coins`, `Wallet`, `Withdraw`, `Help & Support`, and swipeable `My Profile` with `tsnuid`, Name Edit, and bottom Red `LOGOUT`)
- `AddCoinsActivity.kt` -> Matching dark gaming packages, 7-second `Payment Processing...`, crisp centered QR (no clutter/UPI text, Google Pay excluded), 12-digit UTR input, and mandatory screenshot upload
- `WalletHistoryActivity.kt` -> Dark gaming request cards with `PENDING • Approve in 24hr` status and Cloudinary screenshot preview
- `ChatActivity.kt` -> Support chat with `Solved` / `Not Solved` buttons, photo attachment, timestamps, local phone persistence, and 300ms fast polling
- `WebGameActivity.kt` + `assets/slot1.html` + `assets/crash.mp3` -> Spribe Aviator UI with `crash.mp3`, 2 stacked `Bet | Auto` cards, and 400+ realistic Indian player handles
- CI/CD: `.github/workflows/build.yml` (Google Maven mirror + Gradle cache)
