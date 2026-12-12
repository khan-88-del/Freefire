# airpay (Grow Fly Aviator) - Master Project Structure

## 1. Hosting & Database
- GitHub Repo: https://github.com/khan-88-del/Freefire
- Render Live URL: https://grow-fly.onrender.com
- Backend: Python Flask (`main.py`, `requirements.txt`, `static/plane1..3.png`, `static/crash.mp3`) on Render.com (`gunicorn main:app`)
- Firebase DB: `grow-98676` (Embedded split-key auth in `main.py`)
- Admin Panel: https://grow-fly.onrender.com/admin (Password: `atif809047`)

## 2. User Identity, Auth & Support Architecture (`main.py`)
- **8-Digit Alphanumeric `tsnuid`:** Auto-generated on registration (letters + digits, e.g., `A7K9M2X4`), searchable in Admin Panel alongside Name, Phone, and Email.
- **Support Chat with Photo + Timestamps + Restore-on-Send:**
  - Server deletes delivered messages after user reads (`mark_read=1`), while full chat history (text, compressed JPEG photos, IST timestamps) persists in user phone storage (`airpay_chat_storage`).
  - Whenever user sends a new message, their saved phone history is synced back to the Admin inbox so Admin sees the entire conversation again.
  - `Solved` button deletes chat from both phone and server (`POST /api/support/solve/<uid>`); `Not Solved` keeps chat active.

## 3. Android App Structure (`com.airpay.app`)
- `SplashActivity.kt` -> 4.5s timer, 9:16 `splash_bg.png`, thick yellow progress bar, routes to `LoginActivity`
- `LoginActivity.kt` + `activity_login.xml` -> Login & Registration (`Account not found` on wrong password/user, English password non-recovery warning on registration)
- `MainActivity.kt` + `LiquidEngineView.kt` -> Pure White Background (`#FFFFFF`) with distinct colored sharp square-cornered tiles (`4dp` corners): Indigo `AIRPAY SLOT 1` hero card + Emerald `PLAY NOW >`, Teal `Add Coins`, Orange `Withdraw`, Sky-Blue `Help & Support`, and rich `My Profile` page featuring 3-column summary stats, `✎ Edit` Name dialog (`POST /api/user/update-name`), and bottom red `LOGOUT ACCOUNT` button
- `ChatActivity.kt` -> White Material chat with `Solved` / `Not Solved` buttons, photo attachment (`📷`), timestamps, local phone persistence, and 300ms fast polling
- `WebGameActivity.kt` + `assets/slot1.html` + `assets/crash.mp3` -> Spribe Aviator UI with `crash.mp3`, 2 stacked `Bet | Auto` cards, and 400+ realistic Indian player handles in organic bursts
- CI/CD: `.github/workflows/build.yml` (Google Maven mirror + Gradle cache)
