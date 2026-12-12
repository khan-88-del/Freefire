# airpay (Grow Fly Aviator) - Master Project Structure

## 1. Hosting & Database
- GitHub Repo: https://github.com/khan-88-del/Freefire
- Render Live URL: https://grow-fly.onrender.com
- Backend: Python Flask (`main.py`, `requirements.txt`, `static/plane1..3.png`, `static/crash.mp3`) on Render.com (`gunicorn main:app`)
- Firebase DB: `grow-98676` (Embedded split-key auth in `main.py`)
- Admin Panel: https://grow-fly.onrender.com/admin (Default password: `admin123`)

## 2. Admin Panel & Live Customer Care (`main.py`)
- **User Search:** Filter registered users live by Name, Mobile Number, or Email.
- **Top Mail Button (`✉️ Mail` + `🔴` Red Dot + Unread SMS Count):** Polls every 350ms; clicking opens all users who sent messages, and selecting any user opens their full profile (Balance, Profit %, Total Bet/Won, Set Coins, Ban/Unban) + live reply chat.
- **4-Tier Bet-Size Detector & 16s Activity Fail-Safe:** `<=10` → 20x; `<=100` → 16x; `<1000` → 10x; `>5000` → Cap Lock (`<=5x`); Auto-Bot auto-enables if admin has zero touch/scroll/click activity for 16s.

## 3. Android App Structure (`com.airpay.app`)
- `SplashActivity.kt` -> 4.5s timer, 9:16 `splash_bg.png`, thick yellow progress bar, routes to `LoginActivity`
- `LoginActivity.kt` -> Login & Registration (`Account not found` on wrong password/user, `"Your account has been suspended"` alert on banned users)
- `MainActivity.kt` + `LiquidEngineView.kt` -> Natural White Material UI (`#F8FAFC`) with clean `Help & Support` card (unread red badge) + `Slot One` card (`300ms` fast polling)
- `ChatActivity.kt` -> Clean White rounded-bubble chat screen; server deletes delivered messages upon user read (`mark_read=1`), while full chat history stays permanently saved in user phone local storage (`airpay_chat_storage`)
- `WebGameActivity.kt` + `assets/slot1.html` + `assets/crash.mp3` -> Spribe Aviator UI with `crash.mp3` audio, 2 stacked `Bet | Auto` cards, Auto Bet & Auto Cash Out, and 400+ realistic Indian player handles joining in irregular bursts
- CI/CD: `.github/workflows/build.yml` (Google Maven mirror + Gradle cache)
