import os
import json
import re
import time
import math
import hashlib
import secrets
import requests
from datetime import datetime, timezone, timedelta
from flask import Flask, request, jsonify, render_template_string, session, redirect, url_for
from werkzeug.security import generate_password_hash, check_password_hash
import firebase_admin
from firebase_admin import credentials, db

app = Flask(__name__, static_folder="static", static_url_path="/static")
app.secret_key = os.environ.get("SECRET_KEY", "airpay-growfly-super-secret-2026")
ADMIN_PASSWORD = os.environ.get("ADMIN_PASS", "atif809047")
MERCHANT_UPI_ID = "6387982416-oa1b@ibl"
MERCHANT_NAME = "airpay"

CLOUDINARY_CLOUD_NAME = os.environ.get("CLOUDINARY_CLOUD_NAME", "jpidtomz")
CLOUDINARY_API_KEY = os.environ.get("CLOUDINARY_API_KEY", "825381144621767")
CLOUDINARY_API_SECRET = os.environ.get("CLOUDINARY_API_SECRET", "mdx93r1gUaBWNRy_r-NKr0ifquc")

POSSIBLE_URLS = [
    os.environ.get("FIREBASE_DB_URL", "").strip(),
    "https://grow-98676-default-rtdb.firebaseio.com/",
    "https://grow-98676-default-rtdb.asia-southeast1.firebasedatabase.app/"
]
POSSIBLE_URLS = [u for u in POSSIBLE_URLS if u]

_K1 = "-----BEGIN PRIVATE KEY-----\nMIIEvgIBADANBgkqhkiG9w0BAQEFAASCBKgwggSkAgEAAoIBAQCqrBISj31296B9\n"
_K2 = "yKzp9GMQ3a6MG8uu2Cv62kJ4RaJ+Nb9vMluIIXMdyOOhlRcaP/v5/qYlWoOaDtD2\nube1uFJSggsfKR5ywNOxRaKylhrNgcVYY/IXy6eK+SM2VeILLKLbtnyIXpULJ/wB\n"
_K3 = "AfSspbpeuhdS+JPHD8rcaHiiSlHzqY8jaS+Zm2nWVXVk9VdPkZvsUNc8O+hD2NV9\noC7erMLxqxDTUNG+G30enI4oFCNlIUMABdfWxkhjYwwzh/33z6Rw1zPk/8BZBeYo\n"
_K4 = "0pQcOhek8QRw0NKK7KA+Y1rNl4ZBgKFzxyTvBHmUkbOsoSYDU4qxEhLASdRI8IK2\nXQO1OKSvAgMBAAECggEAQoFJi4z5bV3B3rHPW1z9K2nOpc8A+BFJVfcttpMf5gFI\n"
_K5 = "pupfC3VJV75boS+o8HQlWn2VvXF/XY1PdQzaXsfD4F3HOq25rSqhcu75HpDqQdFD\nFpXflNEpaLh7NaWSrxsGHQqHjVYZyt6aTsQ11P7BWD84bn7pisSHHorhExBVzdXO\n"
_K6 = "RgO5L5YnPHwZEm2gJbv48FrWRY5B8My/FKZdiOwddXrdx0JQH8arjRefAv2zb6T7\nfBBv9W/mfDeYMl+CM8ItXB05nI+VKIt1bgrSwEpiEVKAk1vwtQFAnFHN26biX4NB\n"
_K7 = "aIItU+t8WevyFOzwVjHBWISUqZqynzYjCcASaOBRnQKBgQDStGNq9HAK3r9qCXjB\n/Rp3z9m/HrQZPkHLEr8N4DocjKsfe4siSbWlyHmhpvFomEDnUSy0gFk5uLrd8FTg\n"
_K8 = "IEleE8ev3MbMnAG2fwUtBwlQ0i01CDT2BQYtd9X5P3X2/JzMxsX7IlVAeUfrLsPD\nN0Fv9Ac8ehhj5GsZdxz6QMyRcwKBgQDPXJeyibLvBwfNMLmr8uLG8MF4Miz0+ApA\n"
_K9 = "z7N7B+eJWkkNvGWfO/O6su0dzwYQwG6MirSrNJ/47Wi8lx4UV018Kr3t5xmDXiN3\nwmE8U8bo2/3gwyt2GoIm/q9nAQJWkluZVVHSY+KuVW6ko/KTNYHYy3K/t58W57Qt\n"
_K10 = "hHKvGYXg1QKBgFb17DIwQC28UPPKhPRLKalZN10RpvLkJvNRAVkQueseg2Gy83Fr\nSnTpkImPBQNOEztk3TaB4lFYVIdUsTLvIFibgUarr8CygmJ3egNjbAzXMaE5ieIf\n"
_K11 = "oLUTSFReRKlzCKPbRcqoGNdLNstxuYnQPEmgRXxIR9iyZSFVb7g5FjTRAoGBALsh\nfUjC2Xa6aoDzEuwo8hzEkmQtK8MawO4CQp+p33plvv2lYjQUP3ziEfhPptKhRmKQ\n"
_K12 = "nkDO6fsUDOv8mEmVC7kdPW+fmbei0fE2utddZ2kndvJKT0Ny4rfcKWCUWY7U39L9\nWyy5tYzMTmBIEBZnODn0SCbZx7k8+q4FFBYOu3HNAoGBAK5vXLijA3eTVv2vL9iW\n"
_K13 = "M8J8gwmnDx/LfE80Z0M3LbOEmDSOeqgRG59d9guc7aU6Hu33d4jjnlaskW2jSEYJ\nDZiWqXqFdDtHHHCQGLQf9OenoRKGX64sHnVV+yJzjxtkziZrZ+AQAnM1LMcousPZ\ngtefGzI8691awXM94bdqQu+u\n-----END PRIVATE KEY-----\n"

EMBEDDED_CRED = {
    "type": "service_account",
    "project_id": "grow-98676",
    "private_key_id": "596b7b6ec09c20673eb6159c24e7a6a0a944130f",
    "private_key": _K1 + _K2 + _K3 + _K4 + _K5 + _K6 + _K7 + _K8 + _K9 + _K10 + _K11 + _K12 + _K13,
    "client_email": "firebase-adminsdk-fbsvc@grow-98676.iam.gserviceaccount.com",
    "client_id": "111833835347979340977",
    "auth_uri": "https://accounts.google.com/o/oauth2/auth",
    "token_uri": "https://oauth2.googleapis.com/token",
    "auth_provider_x509_cert_url": "https://www.googleapis.com/oauth2/v1/certs",
    "client_x509_cert_url": "https://www.googleapis.com/robot/v1/metadata/x509/firebase-adminsdk-fbsvc%40grow-98676.iam.gserviceaccount.com",
    "universe_domain": "googleapis.com"
}

db_ready = False
db_error = ""

def init_firebase():
    global db_ready, db_error
    cred = credentials.Certificate(EMBEDDED_CRED)
    for url in POSSIBLE_URLS:
        try:
            if firebase_admin._apps:
                for app_inst in list(firebase_admin._apps.values()):
                    firebase_admin.delete_app(app_inst)
            firebase_admin.initialize_app(cred, {'databaseURL': url})
            db.reference("_ping").get()
            db_ready = True
            db_error = ""
            return
        except Exception as e:
            db_error = str(e)

init_firebase()

IST = timezone(timedelta(hours=5, minutes=30))

def ist_time_str():
    return datetime.now(IST).strftime("%d %b %Y, %I:%M %p")

def ist_date_key():
    return datetime.now(IST).strftime("%Y-%m-%d")

def log_user_coin_history(uid, coins, source_label, amount_paid="", tx_id=""):
    """Records every coin addition (old to new) per user in Firebase."""
    if not db_ready or not uid:
        return
    now_ms = int(time.time() * 1000)
    db.reference(f"coin_history/{uid}").push({
        "coins": int(coins),
        "source": str(source_label),
        "amount_paid": str(amount_paid),
        "tx_id": str(tx_id),
        "time_str": ist_time_str(),
        "ts": now_ms
    })

def upload_to_cloudinary(image_b64, folder="airpay_payments"):
    if not image_b64:
        return ""
    try:
        ts = int(time.time())
        params_to_sign = f"folder={folder}&timestamp={ts}{CLOUDINARY_API_SECRET}"
        signature = hashlib.sha1(params_to_sign.encode("utf-8")).hexdigest()
        data_uri = image_b64 if image_b64.startswith("data:") else f"data:image/jpeg;base64,{image_b64}"

        resp = requests.post(
            f"https://api.cloudinary.com/v1_1/{CLOUDINARY_CLOUD_NAME}/image/upload",
            data={
                "file": data_uri,
                "api_key": CLOUDINARY_API_KEY,
                "timestamp": ts,
                "folder": folder,
                "signature": signature
            },
            timeout=20
        )
        res_json = resp.json()
        return str(res_json.get("secure_url", ""))
    except Exception:
        return ""

def generate_tsnuid(existing_users=None):
    letters = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    digits = "23456789"
    pool = letters + digits
    used = {str(u.get("tsnuid", "")).upper() for u in (existing_users or {}).values() if isinstance(u, dict)}
    for _ in range(100):
        chars = [secrets.choice(letters), secrets.choice(digits)]
        chars += [secrets.choice(pool) for _ in range(6)]
        for i in range(len(chars) - 1, 0, -1):
            j = secrets.randbelow(i + 1)
            chars[i], chars[j] = chars[j], chars[i]
        code = "".join(chars)
        if code not in used:
            return code
    return "TSN" + str(secrets.randbelow(89999) + 10000)

def ensure_user_tsnuid(uid, u):
    tsn = str(u.get("tsnuid", "")).strip()
    if len(tsn) == 8:
        return tsn
    tsn = generate_tsnuid()
    if db_ready and uid:
        db.reference(f"users/{uid}").update({"tsnuid": tsn})
    return tsn

# ==================== DAILY UNIQUE RANDOM PAISE PAYMENT ENGINE ====================

ALLOWED_PACKAGES = {
    100: 100,
    200: 200,
    500: 500,
    1000: 1000,
    10000: 10000
}

def generate_daily_unique_amount(base_rupees):
    today_key = ist_date_key()
    used_today = set()
    if db_ready:
        existing = db.reference(f"daily_used_amounts/{today_key}").get() or {}
        if isinstance(existing, dict):
            used_today = set(existing.keys())

    for _ in range(300):
        offset_cents = secrets.randbelow(199) - 99
        if offset_cents == 0:
            offset_cents = 50
        exact_val = round(float(base_rupees) + (offset_cents / 100.0), 2)
        amt_str = f"{exact_val:.2f}"
        safe_key = amt_str.replace(".", "_")
        if safe_key not in used_today:
            if db_ready:
                db.reference(f"daily_used_amounts/{today_key}/{safe_key}").set(int(time.time()))
            return amt_str

    for offset_cents in range(-99, 100):
        if offset_cents == 0:
            continue
        exact_val = round(float(base_rupees) + (offset_cents / 100.0), 2)
        amt_str = f"{exact_val:.2f}"
        safe_key = amt_str.replace(".", "_")
        if safe_key not in used_today:
            if db_ready:
                db.reference(f"daily_used_amounts/{today_key}/{safe_key}").set(int(time.time()))
            return amt_str

    return f"{float(base_rupees) - 0.17:.2f}"

@app.route("/api/payment/create", methods=["POST"])
def api_payment_create():
    if not db_ready:
        return jsonify({"success": False, "message": "Server offline"}), 500
    data = request.get_json(silent=True) or {}
    uid = str(data.get("uid", "")).strip()
    try:
        pkg_amount = int(data.get("package_amount", 0))
    except Exception:
        pkg_amount = 0

    if not uid or pkg_amount not in ALLOWED_PACKAGES:
        return jsonify({"success": False, "message": "Invalid package selected"}), 400

    u = db.reference(f"users/{uid}").get()
    if not u:
        return jsonify({"success": False, "message": "User not found"}), 404

    tsn = ensure_user_tsnuid(uid, u)
    coins_to_credit = ALLOWED_PACKAGES[pkg_amount]
    exact_pay_amount = generate_daily_unique_amount(pkg_amount)

    req_id = "PAY" + datetime.now(IST).strftime("%m%d") + secrets.token_hex(3).upper()
    now_ms = int(time.time() * 1000)
    time_str = ist_time_str()

    upi_uri = (
        f"upi://pay?pa={MERCHANT_UPI_ID}"
        f"&pn={MERCHANT_NAME}"
        f"&am={exact_pay_amount}"
        f"&cu=INR"
        f"&tn={req_id}"
    )

    record = {
        "request_id": req_id,
        "uid": uid,
        "tsnuid": tsn,
        "user_name": u.get("name", "User"),
        "user_phone": u.get("phone", ""),
        "package_rupees": pkg_amount,
        "exact_pay_amount": exact_pay_amount,
        "coins": coins_to_credit,
        "utr": "",
        "screenshot_url": "",
        "status": "CREATED",
        "created_at": now_ms,
        "time_str": time_str,
        "date_key": ist_date_key()
    }
    db.reference(f"payment_requests/{req_id}").set(record)

    return jsonify({
        "success": True,
        "request_id": req_id,
        "exact_pay_amount": exact_pay_amount,
        "coins": coins_to_credit,
        "upi_uri": upi_uri,
        "time_str": time_str
    })

@app.route("/api/payment/submit-proof", methods=["POST"])
def api_payment_submit_proof():
    if not db_ready:
        return jsonify({"success": False, "message": "Server offline"}), 500
    data = request.get_json(silent=True) or {}
    req_id = str(data.get("request_id", "")).strip()
    utr = re.sub(r"\D", "", str(data.get("utr", "")))
    image_b64 = str(data.get("screenshot", "")).strip()

    if not req_id:
        return jsonify({"success": False, "message": "Invalid Request ID"}), 400
    if len(utr) < 10:
        return jsonify({"success": False, "message": "Enter valid 12-digit UTR number"}), 400
    if not image_b64:
        return jsonify({"success": False, "message": "Please upload payment screenshot"}), 400

    req_ref = db.reference(f"payment_requests/{req_id}")
    req_data = req_ref.get()
    if not req_data:
        return jsonify({"success": False, "message": "Payment request not found"}), 404

    cloud_url = upload_to_cloudinary(image_b64, folder="airpay_payments")
    if not cloud_url:
        return jsonify({"success": False, "message": "Screenshot upload failed, retry"}), 500

    req_ref.update({
        "utr": utr,
        "screenshot_url": cloud_url,
        "status": "PENDING",
        "submitted_at": int(time.time() * 1000),
        "time_str": ist_time_str()
    })

    return jsonify({
        "success": True,
        "request_id": req_id,
        "screenshot_url": cloud_url,
        "status": "PENDING"
    })

@app.route("/api/payment/user/<uid>", methods=["GET"])
def api_payment_user_list(uid):
    if not db_ready or not uid:
        return jsonify({"success": True, "requests": []})
    all_reqs = db.reference("payment_requests").get() or {}
    user_reqs = []
    for k, v in all_reqs.items():
        if isinstance(v, dict) and v.get("uid") == uid and v.get("status") != "CREATED":
            user_reqs.append(v)
    user_reqs.sort(key=lambda x: int(x.get("created_at", 0)), reverse=True)
    return jsonify({"success": True, "requests": user_reqs[:50]})

# ==================== ADMIN LIVE APPROVALS & USER COIN HISTORY APIS ====================

@app.route("/api/admin/approvals/pending", methods=["GET"])
def api_admin_approvals_pending():
    if not session.get("is_admin"):
        return jsonify({"success": False}), 403
    if not db_ready:
        return jsonify({"success": True, "count": 0, "items": []})

    raw_reqs = db.reference("payment_requests").get() or {}
    pending = []
    for k, v in raw_reqs.items():
        if isinstance(v, dict) and v.get("status") == "PENDING":
            pending.append({
                "request_id": v.get("request_id", k),
                "uid": v.get("uid", ""),
                "tsnuid": v.get("tsnuid", ""),
                "user_name": v.get("user_name", "User"),
                "user_phone": v.get("user_phone", ""),
                "exact_pay_amount": v.get("exact_pay_amount", "0.00"),
                "coins": int(v.get("coins", 0)),
                "screenshot_url": v.get("screenshot_url", ""),
                "time_str": v.get("time_str", ""),
                "submitted_at": int(v.get("submitted_at", v.get("created_at", 0)))
            })
    pending.sort(key=lambda x: x["submitted_at"], reverse=True)
    return jsonify({"success": True, "count": len(pending), "items": pending})

@app.route("/api/admin/approvals/decide", methods=["POST"])
def api_admin_approvals_decide():
    if not session.get("is_admin"):
        return jsonify({"success": False}), 403
    if not db_ready:
        return jsonify({"success": False}), 500

    data = request.get_json(silent=True) or {}
    req_id = str(data.get("request_id", "")).strip()
    action = str(data.get("action", "")).strip()  # "accept" or "reject"

    req_ref = db.reference(f"payment_requests/{req_id}")
    req_data = req_ref.get()
    if not req_data:
        return jsonify({"success": False, "message": "Request not found"}), 404

    if action == "accept":
        if req_data.get("status") == "PENDING":
            uid = req_data.get("uid")
            coins_add = int(req_data.get("coins", 0))
            exact_amt = str(req_data.get("exact_pay_amount", ""))
            u_ref = db.reference(f"users/{uid}")
            u = u_ref.get() or {}
            curr_bal = int(u.get("balance", 0))
            u_ref.update({"balance": curr_bal + coins_add})
            req_ref.update({"status": "APPROVED", "approved_at": int(time.time() * 1000)})
            log_user_coin_history(uid, coins_add, "Deposit Approved", f"₹{exact_amt}", req_id)
        return jsonify({"success": True, "status": "APPROVED"})

    elif action == "reject":
        req_ref.update({"status": "REJECTED", "rejected_at": int(time.time() * 1000)})
        return jsonify({"success": True, "status": "REJECTED"})

    return jsonify({"success": False}), 400

@app.route("/api/admin/user-coin-history/<uid>", methods=["GET"])
def api_admin_user_coin_history(uid):
    if not session.get("is_admin"):
        return jsonify({"success": False}), 403
    if not db_ready or not uid:
        return jsonify({"success": False}), 400

    u = db.reference(f"users/{uid}").get() or {}
    tsn = ensure_user_tsnuid(uid, u)

    raw_hist = db.reference(f"coin_history/{uid}").get() or {}
    entries = []
    for k, v in raw_hist.items():
        if isinstance(v, dict):
            entries.append({
                "coins": int(v.get("coins", 0)),
                "source": v.get("source", "Coins Added"),
                "amount_paid": v.get("amount_paid", ""),
                "tx_id": v.get("tx_id", ""),
                "time_str": v.get("time_str", ""),
                "ts": int(v.get("ts", 0))
            })

    # Include any approved payment requests if not already in coin_history
    seen_tx = {e["tx_id"] for e in entries if e["tx_id"]}
    all_reqs = db.reference("payment_requests").get() or {}
    for k, r in all_reqs.items():
        if isinstance(r, dict) and r.get("uid") == uid and r.get("status") == "APPROVED":
            rid = r.get("request_id", k)
            if rid not in seen_tx:
                entries.append({
                    "coins": int(r.get("coins", 0)),
                    "source": "Deposit Approved",
                    "amount_paid": f"₹{r.get('exact_pay_amount', '')}",
                    "tx_id": rid,
                    "time_str": r.get("time_str", ""),
                    "ts": int(r.get("approved_at", r.get("created_at", 0)))
                })

    # Sort Old to New (chronological order as requested)
    entries.sort(key=lambda x: x["ts"])

    return jsonify({
        "success": True,
        "user": {
            "uid": uid,
            "tsnuid": tsn,
            "name": u.get("name", "User"),
            "email": u.get("email", ""),
            "phone": u.get("phone", ""),
            "balance": int(u.get("balance", 0))
        },
        "history": entries
    })

# ==================== AVIATOR ENGINE: 4-TIER DETECTOR + UNIQUE BOT + 16s FAILSAFE ====================

BETTING_SECONDS = 25.0
CRASH_HOLD_SECONDS = 2.4
MAX_MULTIPLIER_CAP = 100.00
DEFAULT_MAX_ROUND_PAYOUT = 50000

def get_tier_max_multiplier(active_bets, max_payout=DEFAULT_MAX_ROUND_PAYOUT):
    bets = float(active_bets)
    if bets > 5000:
        safe_cap = math.floor((float(max_payout) / bets) * 100) / 100 if max_payout > 0 else 5.00
        return round(max(1.00, min(5.00, safe_cap)), 2)
    elif bets > 100:
        return 10.00
    elif bets > 10:
        return 16.00
    else:
        return 20.00

def generate_unique_crash(history, active_bets=0, max_payout=DEFAULT_MAX_ROUND_PAYOUT):
    recent = {round(float(x), 2) for x in (history or [])[:25]}
    max_allowed = get_tier_max_multiplier(active_bets, max_payout)

    if max_allowed <= 1.00:
        return 1.00

    for _ in range(150):
        R = secrets.randbelow(10**9) / 10**9
        raw = 0.97 / (1.0 - R)
        if raw < 1.0:
            candidate = 1.00
        else:
            candidate = math.floor(raw * 100) / 100
            if candidate > max_allowed:
                span_cents = max(1, int((max_allowed - 1.01) * 100))
                candidate = round(1.01 + (secrets.randbelow(span_cents) / 100.0), 2)

        candidate = round(min(candidate, max_allowed), 2)
        if candidate not in recent:
            return candidate

    for cents in range(101, int(max_allowed * 100) + 1):
        val = round(cents / 100.0, 2)
        if val not in recent:
            return val
    return 1.00

def compute_exp_multiplier(elapsed_sec, max_cap=MAX_MULTIPLIER_CAP):
    t = max(0.0, float(elapsed_sec))
    val = round(math.exp(0.06 * t), 2)
    return min(val, max_cap)

def get_game_state(include_secret=False):
    now = time.time()
    default_g = {
        "round_id": 1,
        "phase": "WAITING",
        "phase_start": now,
        "crash_point": 2.34,
        "bot_enabled": True,
        "bot_disabled_at": 0.0,
        "manual_next_crash": 0.0,
        "urgent_stop": False,
        "last_crash": 1.00,
        "active_round_bets": 0,
        "max_round_payout": DEFAULT_MAX_ROUND_PAYOUT,
        "history": [1.45, 2.80, 1.00, 5.12, 1.92, 3.40, 1.18, 8.75, 2.10, 1.63]
    }
    if not db_ready:
        return _format_public_state(default_g, now, include_secret)

    ref = db.reference("aviator_live")
    g = ref.get()
    if not g:
        ref.set(default_g)
        return _format_public_state(default_g, now, include_secret)

    history = g.get("history") or []
    if not isinstance(history, list):
        history = list(history.values())

    phase = g.get("phase", "WAITING")
    phase_start = float(g.get("phase_start", now))
    bot_enabled = bool(g.get("bot_enabled", True))
    bot_disabled_at = float(g.get("bot_disabled_at", 0.0))
    crash_point = float(g.get("crash_point", 2.15))
    manual_next = float(g.get("manual_next_crash", 0.0))
    urgent_stop = bool(g.get("urgent_stop", False))
    round_id = int(g.get("round_id", 1))
    last_crash = float(g.get("last_crash", 1.00))
    active_bets = float(g.get("active_round_bets", 0))
    max_payout = float(g.get("max_round_payout", DEFAULT_MAX_ROUND_PAYOUT))

    changed = False

    if not bot_enabled and bot_disabled_at > 0 and (now - bot_disabled_at) >= 16.0:
        bot_enabled = True
        bot_disabled_at = 0.0
        changed = True

    if phase == "WAITING":
        if manual_next >= 1.00:
            crash_point = round(manual_next, 2)
        elapsed_wait = now - phase_start
        if elapsed_wait >= BETTING_SECONDS:
            if manual_next >= 1.00:
                next_cp = round(manual_next, 2)
                manual_next = 0.0
            elif bot_enabled:
                next_cp = generate_unique_crash(history, active_bets, max_payout)
            else:
                next_cp = get_tier_max_multiplier(active_bets, max_payout)

            tier_cap = get_tier_max_multiplier(active_bets, max_payout)
            if next_cp > tier_cap and manual_next == 0.0:
                next_cp = generate_unique_crash(history, active_bets, max_payout)

            if active_bets > 0 and max_payout > 0:
                safe_mult = math.floor((max_payout / active_bets) * 100) / 100
                safe_mult = max(1.00, safe_mult)
                if next_cp > safe_mult:
                    next_cp = round(safe_mult, 2)

            phase = "FLYING"
            phase_start = now
            crash_point = next_cp
            urgent_stop = False
            changed = True

    elif phase == "FLYING":
        elapsed_fly = max(0.0, now - phase_start)
        curr_mult = compute_exp_multiplier(elapsed_fly)

        tier_cap = get_tier_max_multiplier(active_bets, max_payout)
        if curr_mult >= tier_cap and crash_point > tier_cap:
            crash_point = tier_cap

        if active_bets > 0 and max_payout > 0 and (active_bets * curr_mult) >= max_payout:
            urgent_stop = True

        if urgent_stop or curr_mult >= crash_point or curr_mult >= MAX_MULTIPLIER_CAP:
            final_crash = curr_mult if urgent_stop else min(crash_point, MAX_MULTIPLIER_CAP)
            final_crash = round(max(1.00, final_crash), 2)
            history = ([final_crash] + [round(float(x), 2) for x in history])[:25]
            phase = "CRASHED"
            phase_start = now
            last_crash = final_crash
            urgent_stop = False
            active_bets = 0
            changed = True

    elif phase == "CRASHED":
        if (now - phase_start) >= CRASH_HOLD_SECONDS:
            phase = "WAITING"
            phase_start = now
            round_id += 1
            active_bets = 0
            if manual_next >= 1.00:
                crash_point = round(manual_next, 2)
            elif bot_enabled:
                crash_point = generate_unique_crash(history, 0, max_payout)
            else:
                crash_point = 20.00
            changed = True

    g.update({
        "round_id": round_id,
        "phase": phase,
        "phase_start": phase_start,
        "crash_point": crash_point,
        "bot_enabled": bot_enabled,
        "bot_disabled_at": bot_disabled_at,
        "manual_next_crash": manual_next,
        "urgent_stop": urgent_stop,
        "last_crash": last_crash,
        "active_round_bets": active_bets,
        "max_round_payout": max_payout,
        "history": history
    })

    if changed:
        ref.set(g)

    return _format_public_state(g, now, include_secret)

def _format_public_state(g, now, include_secret):
    phase = g["phase"]
    phase_start = float(g["phase_start"])
    live_mult = 1.00
    wait_rem = 0.0
    elapsed_fly = 0.0

    if phase == "WAITING":
        wait_rem = max(0.0, round(BETTING_SECONDS - (now - phase_start), 3))
    elif phase == "FLYING":
        elapsed_fly = max(0.0, now - phase_start)
        live_mult = compute_exp_multiplier(elapsed_fly)
    elif phase == "CRASHED":
        live_mult = float(g["last_crash"])

    bot_disabled_at = float(g.get("bot_disabled_at", 0.0))
    bot_auto_resume_in = 0
    if not bool(g["bot_enabled"]) and bot_disabled_at > 0:
        bot_auto_resume_in = max(0, int(math.ceil(16.0 - (now - bot_disabled_at))))

    res = {
        "round_id": int(g["round_id"]),
        "phase": phase,
        "server_now": now,
        "phase_start": phase_start,
        "elapsed_fly": round(elapsed_fly, 3),
        "wait_remaining": wait_rem,
        "live_multiplier": live_mult,
        "bot_enabled": bool(g["bot_enabled"]),
        "bot_auto_resume_in": bot_auto_resume_in,
        "active_round_bets": float(g.get("active_round_bets", 0)),
        "last_crash": float(g["last_crash"]),
        "max_round_payout": int(g.get("max_round_payout", DEFAULT_MAX_ROUND_PAYOUT)),
        "history": (g.get("history") or [])[:10]
    }
    if include_secret or phase == "CRASHED":
        res["crash_point"] = float(g["crash_point"])
    return res

def get_config():
    default_cfg = {
        "slot1_name": "AIRPAY SLOT 1",
        "notice": "Welcome to airpay"
    }
    if not db_ready:
        return default_cfg
    try:
        cfg = db.reference("app_config").get() or {}
        if cfg.get("slot1_name"):
            default_cfg["slot1_name"] = cfg["slot1_name"]
        if cfg.get("notice"):
            default_cfg["notice"] = cfg["notice"]
    except Exception:
        pass
    return default_cfg

# ==================== SUPPORT CHAT RELAY APIS ====================

@app.route("/api/support/send", methods=["POST"])
def api_support_send():
    if not db_ready:
        return jsonify({"success": False}), 500
    data = request.get_json(silent=True) or {}
    uid = str(data.get("uid", "")).strip()
    sender = str(data.get("sender", "user")).strip()
    text = str(data.get("text", "")).strip()
    image_b64 = str(data.get("image", "")).strip()
    time_str = str(data.get("time_str", "")).strip() or ist_time_str()
    phone_history = data.get("phone_history")

    if not uid or (not text and not image_b64):
        return jsonify({"success": False}), 400

    now_ms = int(time.time() * 1000)
    thread_ref = db.reference(f"support_chats/{uid}")
    thread_data = thread_ref.get() or {}

    if sender == "user" and isinstance(phone_history, list) and len(phone_history) > 0:
        restored_map = {}
        for idx, item in enumerate(phone_history[-100:]):
            if isinstance(item, dict):
                key = str(item.get("id") or f"r_{idx}_{int(item.get('ts', now_ms))}")
                key = re.sub(r'[.#$\[\]/]', '_', key)
                restored_map[key] = {
                    "sender": str(item.get("sender", "user")),
                    "text": str(item.get("text", "")),
                    "image": str(item.get("image", "")),
                    "time_str": str(item.get("time_str", "")),
                    "ts": int(item.get("ts", now_ms))
                }
        thread_ref.child("messages").set(restored_map)
        msg_key = f"u_{now_ms}"
    else:
        msg_ref = thread_ref.child("messages").push({
            "sender": sender,
            "text": text,
            "image": image_b64,
            "time_str": time_str,
            "ts": now_ms
        })
        msg_key = msg_ref.key

    preview = text if text else "📷 Photo"
    if sender == "user":
        unread_admin = int(thread_data.get("unread_admin", 0)) + 1
        thread_ref.update({
            "unread_admin": unread_admin,
            "last_msg": preview,
            "last_ts": now_ms,
            "last_time_str": time_str
        })
    else:
        unread_user = int(thread_data.get("unread_user", 0)) + 1
        thread_ref.update({
            "unread_user": unread_user,
            "last_msg": preview,
            "last_ts": now_ms,
            "last_time_str": time_str
        })

    return jsonify({"success": True, "id": msg_key, "ts": now_ms, "time_str": time_str})

@app.route("/api/support/poll/<uid>", methods=["GET"])
def api_support_poll(uid):
    if not db_ready or not uid:
        return jsonify({"success": False, "unread_user": 0, "messages": []})
    mark_read = request.args.get("mark_read") == "1"
    thread_ref = db.reference(f"support_chats/{uid}")
    t = thread_ref.get() or {}
    msgs_dict = t.get("messages") or {}
    msgs = []
    for k, v in msgs_dict.items():
        if isinstance(v, dict):
            msgs.append({
                "id": k,
                "sender": v.get("sender", "user"),
                "text": v.get("text", ""),
                "image": v.get("image", ""),
                "time_str": v.get("time_str", ""),
                "ts": int(v.get("ts", 0))
            })
    msgs.sort(key=lambda x: x["ts"])

    unread_user = int(t.get("unread_user", 0))
    if mark_read and len(msgs) > 0:
        thread_ref.child("messages").delete()
        thread_ref.update({"unread_user": 0, "unread_admin": 0})
        unread_user = 0

    return jsonify({
        "success": True,
        "unread_user": unread_user,
        "messages": msgs[-100:]
    })

@app.route("/api/support/solve/<uid>", methods=["POST"])
def api_support_solve(uid):
    if not db_ready or not uid:
        return jsonify({"success": False}), 400
    db.reference(f"support_chats/{uid}").delete()
    return jsonify({"success": True})

@app.route("/api/admin/support/inbox", methods=["GET"])
def api_admin_support_inbox():
    if not session.get("is_admin"):
        return jsonify({"success": False}), 403
    if not db_ready:
        return jsonify({"success": True, "total_unread": 0, "threads": []})

    users = db.reference("users").get() or {}
    chats = db.reference("support_chats").get() or {}

    total_unread = 0
    threads = []
    for uid, c in chats.items():
        if not isinstance(c, dict):
            continue
        u = users.get(uid) or {}
        if not u:
            continue
        tsn = ensure_user_tsnuid(uid, u)
        unread = int(c.get("unread_admin", 0))
        total_unread += unread
        t_bet = int(u.get("total_bet", 0))
        t_won = int(u.get("total_won", 0))
        net = t_won - t_bet
        profit_pct = int(round((net * 100.0 / t_bet))) if t_bet > 0 else 0

        threads.append({
            "uid": uid,
            "tsnuid": tsn,
            "name": u.get("name", "User"),
            "email": u.get("email", ""),
            "phone": u.get("phone", ""),
            "balance": int(u.get("balance", 0)),
            "blocked": bool(u.get("blocked", False)),
            "total_bet": t_bet,
            "total_won": t_won,
            "profit_pct": profit_pct,
            "unread_admin": unread,
            "last_msg": c.get("last_msg", ""),
            "last_time_str": c.get("last_time_str", ""),
            "last_ts": int(c.get("last_ts", 0))
        })

    threads.sort(key=lambda x: (x["unread_admin"] > 0, x["last_ts"]), reverse=True)
    return jsonify({"success": True, "total_unread": total_unread, "threads": threads})

@app.route("/api/admin/support/thread/<uid>", methods=["GET"])
def api_admin_support_thread(uid):
    if not session.get("is_admin"):
        return jsonify({"success": False}), 403
    if not db_ready:
        return jsonify({"success": False}), 500

    thread_ref = db.reference(f"support_chats/{uid}")
    t = thread_ref.get() or {}
    if int(t.get("unread_admin", 0)) > 0:
        thread_ref.update({"unread_admin": 0})

    msgs_dict = t.get("messages") or {}
    msgs = []
    for k, v in msgs_dict.items():
        if isinstance(v, dict):
            msgs.append({
                "id": k,
                "sender": v.get("sender", "user"),
                "text": v.get("text", ""),
                "image": v.get("image", ""),
                "time_str": v.get("time_str", ""),
                "ts": int(v.get("ts", 0))
            })
    msgs.sort(key=lambda x: x["ts"])

    u = db.reference(f"users/{uid}").get() or {}
    tsn = ensure_user_tsnuid(uid, u)
    t_bet = int(u.get("total_bet", 0))
    t_won = int(u.get("total_won", 0))
    net = t_won - t_bet
    profit_pct = int(round((net * 100.0 / t_bet))) if t_bet > 0 else 0

    return jsonify({
        "success": True,
        "user": {
            "uid": uid,
            "tsnuid": tsn,
            "name": u.get("name", "User"),
            "email": u.get("email", ""),
            "phone": u.get("phone", ""),
            "balance": int(u.get("balance", 0)),
            "blocked": bool(u.get("blocked", False)),
            "total_bet": t_bet,
            "total_won": t_won,
            "profit_pct": profit_pct
        },
        "messages": msgs[-100:]
    })

@app.route("/api/admin/support/reply", methods=["POST"])
def api_admin_support_reply():
    if not session.get("is_admin"):
        return jsonify({"success": False}), 403
    data = request.get_json(silent=True) or {}
    uid = str(data.get("uid", "")).strip()
    text = str(data.get("text", "")).strip()
    image_b64 = str(data.get("image", "")).strip()
    if not uid or (not text and not image_b64):
        return jsonify({"success": False}), 400

    now_ms = int(time.time() * 1000)
    time_str = ist_time_str()
    thread_ref = db.reference(f"support_chats/{uid}")
    t = thread_ref.get() or {}
    thread_ref.child("messages").push({
        "sender": "admin",
        "text": text,
        "image": image_b64,
        "time_str": time_str,
        "ts": now_ms
    })
    preview = text if text else "📷 Photo"
    thread_ref.update({
        "unread_user": int(t.get("unread_user", 0)) + 1,
        "unread_admin": 0,
        "last_msg": preview,
        "last_time_str": time_str,
        "last_ts": now_ms
    })
    return jsonify({"success": True})

# ==================== AVIATOR BET, CASHOUT & STATE APIS ====================

@app.route("/api/aviator/state", methods=["GET"])
def api_aviator_state():
    return jsonify({"success": True, "game": get_game_state(include_secret=False)})

@app.route("/api/aviator/bet", methods=["POST"])
def api_aviator_bet():
    if not db_ready:
        return jsonify({"success": False, "message": "Server offline"}), 500
    data = request.get_json(silent=True) or {}
    uid = str(data.get("uid", "")).strip()
    slot_idx = int(data.get("slot", 1))
    try:
        amount = int(float(data.get("amount", 0)))
    except Exception:
        amount = 0

    if not uid:
        return jsonify({"success": False, "message": "Please login again"}), 401
    if amount < 10:
        return jsonify({"success": False, "message": "Minimum betting 10"}), 400

    g = get_game_state(include_secret=True)
    target_round_id = g["round_id"] if g["phase"] == "WAITING" else (g["round_id"] + 1)

    u_ref = db.reference(f"users/{uid}")
    u = u_ref.get()
    if not u:
        return jsonify({"success": False, "message": "User not found"}), 404
    if u.get("blocked", False):
        return jsonify({"success": False, "suspended": True, "message": "Your account has been suspended"}), 403

    bal = int(u.get("balance", 0))
    if bal < amount:
        return jsonify({"success": False, "message": "Insufficient coins", "balance": bal}), 400

    new_bal = bal - amount
    total_bet = int(u.get("total_bet", 0)) + amount
    u_ref.update({"balance": new_bal, "total_bet": total_bet})

    bet_key = f"{uid}_{slot_idx}"
    db.reference(f"active_bets/{target_round_id}/{bet_key}").set({
        "uid": uid,
        "slot": slot_idx,
        "amount": amount,
        "cashed_out": False,
        "placed_at": time.time()
    })

    live_ref = db.reference("aviator_live")
    live_data = live_ref.get() or {}
    curr_exposure = float(live_data.get("active_round_bets", 0)) + amount
    updates = {"active_round_bets": curr_exposure}

    if g["phase"] == "WAITING" and float(live_data.get("manual_next_crash", 0)) == 0.0:
        max_p = float(live_data.get("max_round_payout", DEFAULT_MAX_ROUND_PAYOUT))
        tier_cap = get_tier_max_multiplier(curr_exposure, max_p)
        if float(live_data.get("crash_point", 2.0)) > tier_cap:
            updates["crash_point"] = generate_unique_crash(live_data.get("history") or [], curr_exposure, max_p)

    live_ref.update(updates)

    return jsonify({
        "success": True,
        "balance": new_bal,
        "bet": amount,
        "round_id": target_round_id
    })

@app.route("/api/aviator/cashout", methods=["POST"])
def api_aviator_cashout():
    if not db_ready:
        return jsonify({"success": False, "message": "Server offline"}), 500
    data = request.get_json(silent=True) or {}
    uid = str(data.get("uid", "")).strip()
    slot_idx = int(data.get("slot", 1))
    try:
        client_mult = float(data.get("multiplier", 1.0))
    except Exception:
        client_mult = 1.0

    if not uid:
        return jsonify({"success": False, "message": "Invalid user"}), 401

    u_ref = db.reference(f"users/{uid}")
    u = u_ref.get() or {}
    if u.get("blocked", False):
        return jsonify({"success": False, "suspended": True, "message": "Your account has been suspended"}), 403

    g = get_game_state(include_secret=True)
    round_id = g["round_id"]
    phase = g["phase"]
    crash_pt = float(g.get("crash_point", 1.00))

    bet_ref = db.reference(f"active_bets/{round_id}/{uid}_{slot_idx}")
    bet_rec = bet_ref.get()

    if not bet_rec:
        return jsonify({"success": False, "message": "No active bet for this round"}), 400
    if bet_rec.get("cashed_out", False):
        return jsonify({"success": False, "message": "Already cashed out"}), 400

    bet_amount = int(bet_rec.get("amount", 0))

    if phase != "FLYING":
        return jsonify({"success": False, "message": f"Crashed at {g['last_crash']:.2f}x!"}), 400

    server_live_mult = float(g["live_multiplier"])
    effective_mult = round(min(client_mult, server_live_mult), 2)
    if effective_mult <= 1.00:
        effective_mult = round(server_live_mult, 2)

    if effective_mult >= crash_pt or effective_mult <= 1.00:
        return jsonify({"success": False, "message": f"Too late! Crashed at {crash_pt:.2f}x"}), 400

    win_coins = math.floor(bet_amount * effective_mult)

    bet_ref.update({
        "cashed_out": True,
        "cashout_multiplier": effective_mult,
        "payout": win_coins
    })

    bal = int(u.get("balance", 0))
    total_won = int(u.get("total_won", 0)) + win_coins
    new_bal = bal + win_coins
    u_ref.update({"balance": new_bal, "total_won": total_won})

    return jsonify({
        "success": True,
        "balance": new_bal,
        "won": win_coins,
        "multiplier": effective_mult
    })

# ==================== USER & CONFIG APIS ====================

@app.route("/", methods=["GET"])
def home():
    return redirect(url_for("admin_login"))

@app.route("/api/user/update-name", methods=["POST"])
def api_user_update_name():
    if not db_ready:
        return jsonify({"success": False, "message": "Server offline"}), 500
    data = request.get_json(silent=True) or {}
    uid = str(data.get("uid", "")).strip()
    new_name = str(data.get("name", "")).strip()
    if not uid or len(new_name) < 2:
        return jsonify({"success": False, "message": "Enter valid name"}), 400
    u_ref = db.reference(f"users/{uid}")
    if not u_ref.get():
        return jsonify({"success": False, "message": "User not found"}), 404
    u_ref.update({"name": new_name})
    return jsonify({"success": True, "name": new_name})

@app.route("/api/user/<uid>", methods=["GET"])
def api_user_sync(uid):
    if not db_ready:
        return jsonify({"success": False}), 500
    u = db.reference(f"users/{uid}").get()
    if not u:
        return jsonify({"success": False, "deleted": True}), 404
    tsn = ensure_user_tsnuid(uid, u)
    is_blocked = bool(u.get("blocked", False))
    t = db.reference(f"support_chats/{uid}").get() or {}
    return jsonify({
        "success": True,
        "user": {
            "uid": uid,
            "tsnuid": tsn,
            "name": u.get("name", "User"),
            "email": u.get("email", ""),
            "phone": u.get("phone", ""),
            "balance": int(u.get("balance", 0)),
            "blocked": is_blocked,
            "unread_sms": int(t.get("unread_user", 0)),
            "suspend_message": "Your account has been suspended" if is_blocked else ""
        },
        "config": get_config()
    })

@app.route("/api/config", methods=["GET"])
def api_config():
    return jsonify({"success": True, "config": get_config()})

@app.route("/api/register", methods=["POST"])
def api_register():
    if not db_ready:
        return jsonify({"success": False, "message": f"DB Error: {db_error}"}), 500
    data = request.get_json(silent=True) or {}
    name = str(data.get("name", "")).strip()
    email = str(data.get("email", "")).strip().lower()
    phone = re.sub(r"\D", "", str(data.get("phone", "")))[-10:]
    password = str(data.get("password", "")).strip()

    if not name or not email or len(phone) != 10:
        return jsonify({"success": False, "message": "Please enter valid Name, Email and 10-digit Mobile Number"}), 400
    if not re.fullmatch(r"\d{6}", password):
        return jsonify({"success": False, "message": "Password must be 6 digits"}), 400

    users_ref = db.reference("users")
    all_users = users_ref.get() or {}

    for uid, u in all_users.items():
        if u.get("email") == email:
            return jsonify({"success": False, "message": "Email already registered"}), 409
        if u.get("phone") == phone:
            return jsonify({"success": False, "message": "Mobile number already registered"}), 409

    tsnuid = generate_tsnuid(all_users)

    new_user = users_ref.push({
        "tsnuid": tsnuid,
        "name": name,
        "email": email,
        "phone": phone,
        "password_hash": generate_password_hash(password),
        "balance": 0,
        "total_bet": 0,
        "total_won": 0,
        "blocked": False
    })

    return jsonify({
        "success": True,
        "message": "Registration successful",
        "user": {
            "uid": new_user.key,
            "tsnuid": tsnuid,
            "name": name,
            "email": email,
            "phone": phone,
            "balance": 0
        },
        "config": get_config()
    }), 201

@app.route("/api/login", methods=["POST"])
def api_login():
    if not db_ready:
        return jsonify({"success": False, "message": f"DB Error: {db_error}"}), 500
    data = request.get_json(silent=True) or {}
    identifier = str(data.get("identifier", "")).strip().lower()
    password = str(data.get("password", "")).strip()

    if not identifier or not password:
        return jsonify({"success": False, "message": "Enter Email or Mobile Number and Password"}), 400

    clean_phone = re.sub(r"\D", "", identifier)[-10:]
    users_ref = db.reference("users")
    all_users = users_ref.get() or {}

    for uid, u in all_users.items():
        if u.get("email") == identifier or (len(clean_phone) == 10 and u.get("phone") == clean_phone) or str(u.get("tsnuid", "")).lower() == identifier:
            if u.get("blocked", False):
                return jsonify({"success": False, "suspended": True, "message": "Your account has been suspended"}), 403
            if check_password_hash(u.get("password_hash", ""), password):
                tsn = ensure_user_tsnuid(uid, u)
                return jsonify({
                    "success": True,
                    "message": "Login successful",
                    "user": {
                        "uid": uid,
                        "tsnuid": tsn,
                        "name": u.get("name"),
                        "email": u.get("email"),
                        "phone": u.get("phone"),
                        "balance": int(u.get("balance", 0))
                    },
                    "config": get_config()
                }), 200
            else:
                return jsonify({"success": False, "message": "Account not found"}), 401

    return jsonify({"success": False, "message": "Account not found"}), 404

# ==================== ADMIN PANEL WEBSITE ====================

ADMIN_LOGIN_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>airpay Admin Login</title>
<style>
  body { background:#0b0e14; color:#fff; font-family:system-ui,sans-serif; display:flex; align-items:center; justify-content:center; height:100vh; margin:0; }
  .card { background:#161d2b; padding:28px; border-radius:20px; width:90%; max-width:360px; border:1px solid rgba(255,255,255,0.1); box-shadow:0 20px 40px rgba(0,0,0,0.5); }
  h2 { margin:0 0 8px; color:#ffd600; }
  p { color:#94a3b8; font-size:14px; margin:0 0 20px; }
  input { width:100%; box-sizing:border-box; padding:14px; border-radius:12px; border:1px solid #334155; background:#0f172a; color:#fff; margin-bottom:16px; font-size:16px; }
  button { width:100%; padding:14px; border-radius:12px; border:none; background:#ffd600; color:#0b0e14; font-weight:700; font-size:16px; cursor:pointer; }
  .err { color:#f87171; font-size:13px; margin-bottom:12px; }
</style>
</head>
<body>
<form class="card" method="POST" action="/admin">
  <h2>airpay Admin</h2>
  <p>Enter Admin Password</p>
  {% if error %}<div class="err">{{ error }}</div>{% endif %}
  <input type="password" name="password" placeholder="Admin Password" required>
  <button type="submit">Unlock Dashboard</button>
</form>
</body>
</html>
"""

ADMIN_DASHBOARD_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>airpay Slot 1 Control Center</title>
<style>
  body { background:#0b0e14; color:#fff; font-family:system-ui,sans-serif; margin:0; padding:16px; }
  .topbar { display:flex; justify-content:space-between; align-items:center; margin-bottom:16px; gap:8px; flex-wrap:wrap; }
  .topbar h1 { font-size:19px; margin:0; color:#ffd600; }
  .top-actions { display:flex; align-items:center; gap:8px; }
  .nav-pill-btn {
    position:relative;
    background:#161d2b;
    border:1.5px solid #334155;
    color:#fff;
    padding:8px 12px;
    border-radius:12px;
    font-size:13px;
    font-weight:800;
    cursor:pointer;
    display:flex;
    align-items:center;
    gap:6px;
  }
  .nav-pill-btn.has-alert {
    border-color:#ef4444;
    background:#311219;
    box-shadow:0 0 12px rgba(239,68,68,0.4);
  }
  .red-dot {
    width:9px; height:9px; border-radius:50%; background:#ef4444;
    display:none;
  }
  .nav-pill-btn.has-alert .red-dot { display:inline-block; }
  .cnt-badge {
    background:#ef4444; color:#fff; font-size:11px; font-weight:900;
    padding:2px 6px; border-radius:999px; display:none;
  }
  .nav-pill-btn.has-alert .cnt-badge { display:inline-block; }

  .logout { color:#f87171; text-decoration:none; font-weight:700; font-size:13px; margin-left:4px; }
  .card { background:#161d2b; padding:18px; border-radius:18px; margin-bottom:18px; border:1px solid rgba(255,255,255,0.08); }
  .card h2 { margin:0 0 12px; font-size:17px; color:#fff; }
  .live-box { background:#0f172a; padding:14px; border-radius:14px; border:1px solid #1e293b; text-align:center; margin-bottom:14px; }
  .live-mult { font-size:34px; font-weight:900; color:#00e5ff; }
  .live-phase { font-size:12px; color:#94a3b8; text-transform:uppercase; letter-spacing:1px; }
  .preset-grid { display:grid; grid-template-columns:repeat(4, 1fr); gap:8px; margin-bottom:12px; }
  .btn { padding:12px; border-radius:10px; border:none; font-weight:800; cursor:pointer; font-size:13px; }
  .btn-urgent { background:#dc2626; color:#fff; width:100%; font-size:16px; padding:15px; margin-bottom:14px; box-shadow:0 4px 18px rgba(220,38,38,0.45); }
  .btn-preset { background:#1e293b; color:#ffd600; border:1px solid #334155; }
  .btn-yellow { background:#ffd600; color:#0b0e14; width:100%; }
  .btn-cyan { background:#00e5ff; color:#0b0e14; }
  .btn-green { background:#22c55e; color:#0b0e14; flex:1; }
  .btn-red { background:#ef4444; color:#fff; flex:1; }
  label { display:block; font-size:13px; color:#94a3b8; margin-bottom:6px; }
  input[type=text], input[type=number] { width:100%; box-sizing:border-box; padding:11px; border-radius:10px; border:1px solid #334155; background:#0f172a; color:#fff; margin-bottom:12px; font-size:14px; }
  .bot-row { display:flex; align-items:center; justify-content:space-between; background:#0f172a; padding:12px 14px; border-radius:12px; margin-bottom:14px; border:1px solid #1e293b; }
  .bot-row input[type=checkbox] { width:22px; height:22px; accent-color:#28a745; }
  .hist-wrap { display:flex; flex-wrap:wrap; gap:6px; }
  .hist-pill { background:#0f172a; padding:6px 10px; border-radius:999px; font-size:12px; font-weight:800; color:#38bdf8; border:1px solid #1e293b; }
  .user-item { background:#0f172a; padding:14px; border-radius:12px; margin-bottom:10px; border:1px solid #1e293b; }
  .user-clickable { cursor:pointer; transition:border-color 0.15s; }
  .user-clickable:hover { border-color:#38BDF8; }
  .user-head { display:flex; justify-content:space-between; align-items:center; font-weight:700; margin-bottom:6px; }
  .tsn-tag { background:#1e293b; color:#00e5ff; font-size:11px; font-weight:900; padding:2px 7px; border-radius:6px; letter-spacing:0.6px; }
  .profit-badge { font-size:12px; font-weight:900; padding:3px 8px; border-radius:8px; }
  .prof-pos { background:rgba(52,211,153,0.15); color:#34d399; }
  .prof-neg { background:rgba(248,113,113,0.15); color:#f87171; }
  .user-sub { font-size:13px; color:#94a3b8; margin-bottom:10px; }
  .row { display:flex; gap:8px; align-items:center; }
  .row input { margin-bottom:0; }
  .msg { background:#065f46; color:#34d399; padding:12px; border-radius:10px; margin-bottom:14px; font-size:14px; }
  .proof-img {
    width:100%; max-height:240px; object-fit:contain;
    background:#05070b; border:1px solid #334155; border-radius:10px;
    margin:8px 0 10px; cursor:pointer;
  }

  .modal-bg {
    display:none; position:fixed; inset:0; background:rgba(0,0,0,0.86);
    z-index:999; padding:14px; overflow-y:auto;
  }
  .modal-card {
    background:#161d2b; border:1px solid #334155; border-radius:18px;
    max-width:460px; margin:16px auto; padding:16px;
  }
  .modal-top { display:flex; justify-content:space-between; align-items:center; margin-bottom:12px; }
  .thread-item {
    background:#0f172a; border:1px solid #1e293b; border-radius:12px;
    padding:12px; margin-bottom:8px; cursor:pointer;
    display:flex; justify-content:space-between; align-items:center;
  }
  .thread-item.unread { border-color:#ef4444; background:#231318; }
  .chat-box {
    background:#0b0e14; border:1px solid #1e293b; border-radius:12px;
    height:260px; overflow-y:auto; padding:10px; display:flex; flex-direction:column; gap:8px;
    margin-bottom:10px;
  }
  .c-msg { max-width:82%; padding:8px 12px; border-radius:12px; font-size:13px; line-height:1.35; }
  .c-user { align-self:flex-start; background:#1e293b; color:#fff; }
  .c-admin { align-self:flex-end; background:#ffd600; color:#0b0e14; font-weight:700; }
  .c-time { font-size:10px; opacity:0.65; margin-top:4px; display:block; }
  .c-img { max-width:100%; border-radius:8px; margin-bottom:4px; display:block; }
  .hist-entry {
    background:#0f172a; border:1px solid #1e293b; border-radius:10px;
    padding:10px 12px; margin-bottom:8px;
    display:flex; justify-content:space-between; align-items:center;
  }
</style>
</head>
<body>
  <div class="topbar">
    <h1>airpay Admin</h1>
    <div class="top-actions">
      <button id="adminApproveBtn" class="nav-pill-btn" onclick="openApprovalsModal()">
        <span class="red-dot"></span>
        <span>✓ Approvals</span>
        <span class="cnt-badge" id="adminApproveCount">0</span>
      </button>
      <button id="adminMailBtn" class="nav-pill-btn" onclick="openInboxModal()">
        <span class="red-dot"></span>
        <span>✉️ Mail</span>
        <span class="cnt-badge" id="adminSmsCount">0</span>
      </button>
      <a href="/admin/logout" class="logout">Logout</a>
    </div>
  </div>

  {% if msg %}<div class="msg">{{ msg }}</div>{% endif %}

  <!-- SEPARATE APPROVALS POPUP MODAL (20ms LIVE REFRESH) -->
  <div id="approvalsModal" class="modal-bg">
    <div class="modal-card">
      <div class="modal-top">
        <h3 style="margin:0;color:#ffd600;">Pending Coin Approvals</h3>
        <button onclick="closeApprovalsModal()" style="background:none;border:none;color:#94a3b8;font-size:20px;font-weight:900;cursor:pointer;">✕</button>
      </div>
      <div id="approvalsListContainer"></div>
    </div>
  </div>

  <!-- USER ALL OLD-TO-NEW COIN HISTORY MODAL -->
  <div id="coinHistoryModal" class="modal-bg">
    <div class="modal-card">
      <div class="modal-top">
        <h3 id="coinHistTitle" style="margin:0;color:#00e5ff;">User Coin History</h3>
        <button onclick="closeCoinHistoryModal()" style="background:none;border:none;color:#94a3b8;font-size:20px;font-weight:900;cursor:pointer;">✕</button>
      </div>
      <div id="coinHistSummary" style="font-size:13px;color:#94a3b8;margin-bottom:12px;"></div>
      <div id="coinHistList"></div>
    </div>
  </div>

  <!-- MAIL INBOX & USER PROFILE CHAT MODAL -->
  <div id="mailModal" class="modal-bg">
    <div class="modal-card">
      <div class="modal-top">
        <h3 id="modalTitle" style="margin:0;color:#ffd600;">User Support Messages</h3>
        <button onclick="closeInboxModal()" style="background:none;border:none;color:#94a3b8;font-size:20px;font-weight:900;cursor:pointer;">✕</button>
      </div>

      <div id="inboxListView"></div>

      <div id="userChatView" style="display:none;">
        <button onclick="backToInbox()" style="background:#1e293b;color:#00e5ff;border:none;padding:6px 12px;border-radius:8px;font-weight:700;margin-bottom:10px;cursor:pointer;">← Back to All Messages</button>
        <div id="selectedUserProfile" class="user-item"></div>
        <div id="adminChatBox" class="chat-box"></div>
        <div class="row">
          <label for="adminPhotoInput" style="background:#1e293b;color:#00e5ff;padding:10px 12px;border-radius:10px;margin:0;cursor:pointer;font-weight:800;">📷</label>
          <input type="file" id="adminPhotoInput" accept="image/*" style="display:none;" onchange="sendAdminPhoto(this)">
          <input type="text" id="adminReplyInput" placeholder="Write reply to user..." onkeydown="if(event.key==='Enter') sendAdminReply()">
          <button onclick="sendAdminReply()" class="btn btn-cyan">Send</button>
        </div>
      </div>
    </div>
  </div>

  <div class="card">
    <h2>Slot One Live Control & Bet Detector</h2>

    <div class="live-box">
      <div class="live-phase" id="livePhase">{{ game.phase }}</div>
      <div class="live-mult" id="liveMult">{{ "%.2f"|format(game.live_multiplier) }}x</div>
      <div style="font-size:12px;color:#94a3b8;margin-top:4px;">
        Crash Point: <b id="targetVal" style="color:#ffd600;">{{ "%.2f"|format(game.crash_point) }}x</b> •
        Active Bets: <b id="activeBetsVal" style="color:#00e5ff;">{{ game.active_round_bets|int }} Coins</b>
      </div>
      <div style="font-size:11px;color:#64748b;margin-top:4px;">
        4-Tier Rule: ≤10 → 20x | ≤100 → 16x | &lt;1000 → 10x | &gt;5000 → Cap Lock (≤5x)
      </div>
    </div>

    <form method="POST" action="/admin/aviator-control">
      <button type="submit" name="action" value="urgent_stop" class="btn btn-urgent">🛑 URGENT STOP / CRASH NOW</button>
    </form>

    <label>Set Next Match Crash Point (25s Timer me set karein)</label>
    <form method="POST" action="/admin/aviator-control" class="preset-grid">
      <button type="submit" name="preset" value="1.00" class="btn btn-preset">1.00x</button>
      <button type="submit" name="preset" value="1.56" class="btn btn-preset">1.56x</button>
      <button type="submit" name="preset" value="3.57" class="btn btn-preset">3.57x</button>
      <button type="submit" name="preset" value="4.50" class="btn btn-preset">4.50x</button>
    </form>

    <form method="POST" action="/admin/aviator-control" class="row" style="margin-bottom:14px;">
      <input type="number" step="0.01" min="1.00" max="100.00" name="custom_crash" placeholder="Custom e.g. 2.75" required>
      <button type="submit" name="action" value="set_custom" class="btn btn-cyan">Set Next</button>
    </form>

    <form method="POST" action="/admin/aviator-control" class="bot-row" id="botForm">
      <div>
        <div style="font-weight:700;font-size:14px;">🤖 Auto-Bot (Unique Non-Repeating + 16s Fail-Safe)</div>
        <div id="botSubText" style="font-size:12px;color:#94a3b8;">
          {% if game.bot_enabled %}
            Active: Har baar bilkul alag random number par crash karega
          {% else %}
            OFF: Koi touch/scroll nahi hua to {{ game.bot_auto_resume_in }}s me bot auto ON hoga
          {% endif %}
        </div>
      </div>
      <input type="hidden" name="action" value="toggle_bot">
      <input type="checkbox" id="botCheckbox" name="bot_enabled" onchange="this.form.submit()" {{ 'checked' if game.bot_enabled else '' }}>
    </form>

    <form method="POST" action="/admin/aviator-control" class="row" style="margin-bottom:14px;">
      <input type="number" min="100" name="max_round_payout" value="{{ game.max_round_payout }}" placeholder="Max Round Payout Cap">
      <button type="submit" name="action" value="set_payout_cap" class="btn btn-cyan">Set Cap</button>
    </form>

    <label>Last 10 Rounds Record</label>
    <div class="hist-wrap" id="adminHist">
      {% for h in game.history %}
      <span class="hist-pill">{{ "%.2f"|format(h) }}x</span>
      {% endfor %}
    </div>
  </div>

  <div class="card">
    <h2>Slot One Display Settings</h2>
    <form method="POST" action="/admin/save-config">
      <label>Slot 1 Title</label>
      <input type="text" name="slot1_name" value="{{ config.slot1_name }}">
      <label>App Top Notice</label>
      <input type="text" name="notice" value="{{ config.notice }}">
      <button type="submit" class="btn btn-yellow">Save Settings</button>
    </form>
  </div>

  <div class="card">
    <h2>Registered Users ({{ users|length }})</h2>
    <div style="font-size:12px;color:#94a3b8;margin-bottom:8px;">Tap any user card to view full old-to-new coin history</div>
    <input type="text" id="userSearchInput" oninput="filterUsers()" placeholder="🔍 Search by Name, Mobile Number, Email, or tsnuid...">
    <div id="usersListContainer">
      {% for uid, u in users.items() %}
      {% set t_bet = u.total_bet or 0 %}
      {% set t_won = u.total_won or 0 %}
      {% set net = t_won - t_bet %}
      {% set profit_pct = ((net * 100.0 / t_bet)|round|int) if t_bet > 0 else 0 %}
      <div class="user-item user-clickable searchable-user"
           data-search="{{ (u.name ~ ' ' ~ u.phone ~ ' ' ~ u.email ~ ' ' ~ (u.tsnuid or ''))|lower }}"
           onclick="openUserCoinHistory('{{ uid }}')">
        <div class="user-head">
          <span>{{ u.name }} <span class="tsn-tag">{{ u.tsnuid or 'N/A' }}</span> • <b style="color:#ffd600;">{{ u.balance or 0 }} Coins</b></span>
          <span class="profit-badge {{ 'prof-pos' if profit_pct >= 0 else 'prof-neg' }}">
            Profit: {{ '+' if profit_pct >= 0 else '' }}{{ profit_pct }}%
          </span>
        </div>
        <div class="user-sub">{{ u.email }} • {{ u.phone }} | Bet: {{ t_bet }} • Won: {{ t_won }}</div>
        <div class="row" style="margin-bottom:8px;" onclick="event.stopPropagation()">
          <button type="button" class="btn btn-preset" style="width:100%;" onclick="openUserChat('{{ uid }}')">💬 Open Profile & Chat</button>
        </div>
        <form class="row" method="POST" action="/admin/update-user" onclick="event.stopPropagation()">
          <input type="hidden" name="uid" value="{{ uid }}">
          <input type="number" name="balance" value="{{ u.balance or 0 }}" placeholder="Coins">
          <button type="submit" name="action" value="balance" class="btn btn-cyan">Set Coins</button>
          <button type="submit" name="action" value="toggle_block" class="btn btn-red">
            {{ 'Unban' if u.blocked else 'Ban' }}
          </button>
        </form>
      </div>
      {% else %}
      <p style="color:#64748b; font-size:14px;">Abhi koi user registered nahi hai.</p>
      {% endfor %}
    </div>
  </div>

<script>
  function filterUsers() {
    const q = (document.getElementById("userSearchInput").value || "").trim().toLowerCase();
    document.querySelectorAll(".searchable-user").forEach(el => {
      const hay = el.getAttribute("data-search") || "";
      el.style.display = (!q || hay.includes(q)) ? "block" : "none";
    });
  }

  // ==================== SEPARATE APPROVALS MODAL (20ms POLLING) ====================
  let lastRenderedApprovalsHash = "";
  let isPollingApprovals = false;

  function openApprovalsModal() {
    document.getElementById("approvalsModal").style.display = "block";
    lastRenderedApprovalsHash = "";
    pollApprovals();
  }

  function closeApprovalsModal() {
    document.getElementById("approvalsModal").style.display = "none";
  }

  async function decideApproval(reqId, action) {
    // Optimistically remove card immediately
    const cardEl = document.getElementById("apr_" + reqId);
    if (cardEl) cardEl.remove();

    try {
      await fetch("/api/admin/approvals/decide", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ request_id: reqId, action: action })
      });
      lastRenderedApprovalsHash = "";
      pollApprovals();
    } catch (e) {}
  }

  async function pollApprovals() {
    if (isPollingApprovals) return;
    isPollingApprovals = true;
    try {
      const r = await fetch("/api/admin/approvals/pending");
      const d = await r.json();
      if (!d.success) return;

      const btn = document.getElementById("adminApproveBtn");
      const cnt = document.getElementById("adminApproveCount");
      if (d.count > 0) {
        btn.classList.add("has-alert");
        cnt.innerText = d.count;
      } else {
        btn.classList.remove("has-alert");
        cnt.innerText = "0";
      }

      if (document.getElementById("approvalsModal").style.display === "block") {
        const hash = JSON.stringify(d.items.map(x => x.request_id));
        if (hash !== lastRenderedApprovalsHash) {
          lastRenderedApprovalsHash = hash;
          const container = document.getElementById("approvalsListContainer");
          if (!d.items || d.items.length === 0) {
            container.innerHTML = `<p style="color:#64748b;font-size:13px;text-align:center;padding:24px 0;">Abhi koi pending approval nahi hai.</p>`;
          } else {
            container.innerHTML = d.items.map(item => `
              <div class="user-item" id="apr_${item.request_id}">
                <div class="user-head">
                  <span>${item.user_name} <span class="tsn-tag">${item.tsnuid}</span></span>
                  <span style="color:#ffd600;font-size:15px;">₹${item.exact_pay_amount} → ${item.coins} Coins</span>
                </div>
                <div class="user-sub">
                  Transaction ID: <b style="color:#00e5ff;">${item.request_id}</b> • ${item.time_str}
                </div>
                ${item.screenshot_url ? `<a href="${item.screenshot_url}" target="_blank"><img src="${item.screenshot_url}" class="proof-img"></a>` : ""}
                <div class="row">
                  <button type="button" class="btn btn-green" onclick="decideApproval('${item.request_id}', 'accept')">✓ Accept</button>
                  <button type="button" class="btn btn-red" onclick="decideApproval('${item.request_id}', 'reject')">✕ Reject</button>
                </div>
              </div>
            `).join("");
          }
        }
      }
    } catch (e) {
    } finally {
      isPollingApprovals = false;
    }
  }
  setInterval(pollApprovals, 20);
  pollApprovals();

  // ==================== USER OLD-TO-NEW COIN HISTORY MODAL ====================
  function closeCoinHistoryModal() {
    document.getElementById("coinHistoryModal").style.display = "none";
  }

  async function openUserCoinHistory(uid) {
    document.getElementById("coinHistoryModal").style.display = "block";
    document.getElementById("coinHistTitle").innerText = "Loading Coin History...";
    document.getElementById("coinHistSummary").innerText = "";
    document.getElementById("coinHistList").innerHTML = "";

    try {
      const r = await fetch("/api/admin/user-coin-history/" + uid);
      const d = await r.json();
      if (!d.success) return;
      const u = d.user;
      document.getElementById("coinHistTitle").innerText = `${u.name} (${u.tsnuid})`;
      document.getElementById("coinHistSummary").innerHTML =
        `Current Balance: <b style="color:#ffd600;">${u.balance} Coins</b> • ${u.phone} • Old to New Records (${d.history.length})`;

      const listEl = document.getElementById("coinHistList");
      if (!d.history || d.history.length === 0) {
        listEl.innerHTML = `<p style="color:#64748b;font-size:13px;text-align:center;padding:24px 0;">Is user ki abhi koi coin history nahi hai.</p>`;
      } else {
        listEl.innerHTML = d.history.map((h, idx) => `
          <div class="hist-entry">
            <div>
              <div style="font-weight:800;font-size:13.5px;color:#fff;">#${idx + 1} • ${h.source} ${h.amount_paid ? `(${h.amount_paid})` : ""}</div>
              <div style="font-size:11px;color:#94a3b8;margin-top:3px;">${h.tx_id ? `ID: ${h.tx_id} • ` : ""}${h.time_str}</div>
            </div>
            <div style="font-weight:900;font-size:14px;color:#22c55e;">+${h.coins} Coins</div>
          </div>
        `).join("");
      }
    } catch (e) {}
  }

  // ==================== MAIL INBOX & CHAT ====================
  let activeChatUid = "";

  function openInboxModal() {
    document.getElementById("mailModal").style.display = "block";
    backToInbox();
    pollInbox();
  }

  function closeInboxModal() {
    document.getElementById("mailModal").style.display = "none";
    activeChatUid = "";
  }

  function backToInbox() {
    activeChatUid = "";
    document.getElementById("modalTitle").innerText = "User Support Messages";
    document.getElementById("inboxListView").style.display = "block";
    document.getElementById("userChatView").style.display = "none";
  }

  async function openUserChat(uid) {
    document.getElementById("mailModal").style.display = "block";
    activeChatUid = uid;
    document.getElementById("inboxListView").style.display = "none";
    document.getElementById("userChatView").style.display = "block";
    await loadUserThread(uid);
  }

  async function loadUserThread(uid) {
    try {
      const r = await fetch("/api/admin/support/thread/" + uid);
      const d = await r.json();
      if (!d.success) return;
      const u = d.user;
      document.getElementById("modalTitle").innerText = u.name + " (" + u.tsnuid + ")";
      const profCls = u.profit_pct >= 0 ? "prof-pos" : "prof-neg";
      const profSign = u.profit_pct >= 0 ? "+" : "";
      document.getElementById("selectedUserProfile").innerHTML = `
        <div class="user-head">
          <span>${u.name} <span class="tsn-tag">${u.tsnuid}</span> • <b style="color:#ffd600;">${u.balance} Coins</b></span>
          <span class="profit-badge ${profCls}">Profit: ${profSign}${u.profit_pct}%</span>
        </div>
        <div class="user-sub">${u.email} • ${u.phone}<br>Total Bet: ${u.total_bet} | Total Won: ${u.total_won}</div>
        <form class="row" method="POST" action="/admin/update-user">
          <input type="hidden" name="uid" value="${u.uid}">
          <input type="number" name="balance" value="${u.balance}">
          <button type="submit" name="action" value="balance" class="btn btn-cyan">Set Coins</button>
          <button type="submit" name="action" value="toggle_block" class="btn btn-red">${u.blocked ? "Unban" : "Ban"}</button>
        </form>
      `;

      const box = document.getElementById("adminChatBox");
      const wasBottom = box.scrollTop + box.clientHeight >= box.scrollHeight - 25;
      box.innerHTML = (d.messages || []).map(m => {
        const imgTag = m.image ? `<img class="c-img" src="data:image/jpeg;base64,${m.image}">` : "";
        const txtTag = m.text ? `<div>${m.text}</div>` : "";
        const timeTag = m.time_str ? `<span class="c-time">${m.time_str}</span>` : "";
        return `<div class="c-msg ${m.sender === 'admin' ? 'c-admin' : 'c-user'}">${imgTag}${txtTag}${timeTag}</div>`;
      }).join("") || `<div style="color:#64748b;font-size:12px;text-align:center;margin-top:95px;">No active messages</div>`;
      if (wasBottom) box.scrollTop = box.scrollHeight;
    } catch (e) {}
  }

  async function sendAdminReply() {
    const inp = document.getElementById("adminReplyInput");
    const txt = (inp.value || "").trim();
    if (!txt || !activeChatUid) return;
    inp.value = "";
    await fetch("/api/admin/support/reply", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ uid: activeChatUid, text: txt })
    });
    await loadUserThread(activeChatUid);
  }

  function sendAdminPhoto(inputEl) {
    const file = inputEl.files && inputEl.files[0];
    if (!file || !activeChatUid) return;
    const reader = new FileReader();
    reader.onload = function(ev) {
      const img = new Image();
      img.onload = async function() {
        const canvas = document.createElement("canvas");
        const maxW = 540;
        const scale = Math.min(1, maxW / img.width);
        canvas.width = img.width * scale;
        canvas.height = img.height * scale;
        canvas.getContext("2d").drawImage(img, 0, 0, canvas.width, canvas.height);
        const b64 = canvas.toDataURL("image/jpeg", 0.65).split(",")[1];
        await fetch("/api/admin/support/reply", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ uid: activeChatUid, text: "", image: b64 })
        });
        await loadUserThread(activeChatUid);
      };
      img.src = ev.target.result;
    };
    reader.readAsDataURL(file);
    inputEl.value = "";
  }

  async function pollInbox() {
    try {
      const r = await fetch("/api/admin/support/inbox");
      const d = await r.json();
      if (!d.success) return;

      const btn = document.getElementById("adminMailBtn");
      const cnt = document.getElementById("adminSmsCount");
      if (d.total_unread > 0) {
        btn.classList.add("has-alert");
        cnt.innerText = d.total_unread;
      } else {
        btn.classList.remove("has-alert");
        cnt.innerText = "0";
      }

      if (document.getElementById("mailModal").style.display === "block" && !activeChatUid) {
        const list = document.getElementById("inboxListView");
        list.innerHTML = (d.threads || []).map(t => `
          <div class="thread-item ${t.unread_admin > 0 ? 'unread' : ''}" onclick="openUserChat('${t.uid}')">
            <div>
              <div style="font-weight:800;font-size:14px;">${t.name} <span class="tsn-tag">${t.tsnuid}</span></div>
              <div style="font-size:12px;color:#cbd5e1;margin-top:3px;">${t.last_msg} <span style="color:#64748b;font-size:10px;">${t.last_time_str || ''}</span></div>
            </div>
            ${t.unread_admin > 0 ? `<span style="background:#ef4444;color:#fff;font-size:11px;font-weight:900;padding:3px 8px;border-radius:999px;">${t.unread_admin} new</span>` : `<span style="color:#64748b;font-size:11px;">Open →</span>`}
          </div>
        `).join("") || `<p style="color:#64748b;font-size:13px;text-align:center;">Abhi kisi user ka message nahi aaya hai.</p>`;
      }

      if (activeChatUid) {
        await loadUserThread(activeChatUid);
      }
    } catch (e) {}
  }

  let lastBeatSent = 0;
  async function reportAdminActivity() {
    const cb = document.getElementById("botCheckbox");
    if (!cb || cb.checked) return;
    const now = Date.now();
    if (now - lastBeatSent < 1200) return;
    lastBeatSent = now;
    try {
      const r = await fetch("/api/admin/heartbeat", { method: "POST" });
      const d = await r.json();
      if (d.success && !d.bot_enabled) {
        const sub = document.getElementById("botSubText");
        if (sub) sub.innerText = "OFF: Touch/Scroll detected — timer reset (16s)";
      }
    } catch (e) {}
  }

  ["touchstart", "touchmove", "scroll", "click", "mousemove", "keydown"].forEach(evt => {
    window.addEventListener(evt, reportAdminActivity, { passive: true });
  });

  setInterval(pollInbox, 350);
  pollInbox();

  setInterval(async () => {
    try {
      const r = await fetch("/api/admin/aviator-state");
      const d = await r.json();
      if (!d.success) return;
      const g = d.game;
      document.getElementById("livePhase").innerText = g.phase + (g.phase === "WAITING" ? ` (${Math.ceil(g.wait_remaining)}s)` : "");
      document.getElementById("liveMult").innerText = parseFloat(g.live_multiplier).toFixed(2) + "x";
      document.getElementById("targetVal").innerText = parseFloat(g.crash_point).toFixed(2) + "x";
      document.getElementById("activeBetsVal").innerText = Math.round(g.active_round_bets || 0) + " Coins";
      document.getElementById("adminHist").innerHTML = (g.history || []).map(x => `<span class="hist-pill">${parseFloat(x).toFixed(2)}x</span>`).join("");

      const cb = document.getElementById("botCheckbox");
      const sub = document.getElementById("botSubText");
      if (cb) cb.checked = !!g.bot_enabled;
      if (sub) {
        sub.innerText = g.bot_enabled
          ? "Active: Har baar bilkul alag random number par crash karega"
          : `OFF: Koi touch/scroll nahi hua to ${g.bot_auto_resume_in}s me bot auto ON hoga`;
      }
    } catch(e) {}
  }, 600);
</script>
</body>
</html>
"""

@app.route("/api/admin/heartbeat", methods=["POST"])
def api_admin_heartbeat():
    if not session.get("is_admin"):
        return jsonify({"success": False}), 403
    if not db_ready:
        return jsonify({"success": False}), 500
    ref = db.reference("aviator_live")
    g = ref.get() or {}
    if not bool(g.get("bot_enabled", True)):
        now = time.time()
        ref.update({"bot_disabled_at": now})
        return jsonify({"success": True, "bot_enabled": False, "bot_auto_resume_in": 16})
    return jsonify({"success": True, "bot_enabled": True, "bot_auto_resume_in": 0})

@app.route("/api/admin/aviator-state", methods=["GET"])
def api_admin_aviator_state():
    if not session.get("is_admin"):
        return jsonify({"success": False}), 403
    return jsonify({"success": True, "game": get_game_state(include_secret=True)})

@app.route("/admin", methods=["GET", "POST"])
def admin_login():
    if session.get("is_admin"):
        return redirect(url_for("admin_dashboard"))
    error = None
    if request.method == "POST":
        if request.form.get("password") == ADMIN_PASSWORD:
            session["is_admin"] = True
            return redirect(url_for("admin_dashboard"))
        error = "Incorrect Admin Password"
    return render_template_string(ADMIN_LOGIN_HTML, error=error)

@app.route("/admin/dashboard")
def admin_dashboard():
    if not session.get("is_admin"):
        return redirect(url_for("admin_login"))
    users = {}
    if db_ready:
        try:
            users = db.reference("users").get() or {}
            for uid, u in users.items():
                if isinstance(u, dict) and len(str(u.get("tsnuid", ""))) != 8:
                    u["tsnuid"] = ensure_user_tsnuid(uid, u)
        except Exception:
            pass
    return render_template_string(
        ADMIN_DASHBOARD_HTML,
        config=get_config(),
        game=get_game_state(include_secret=True),
        users=users,
        msg=request.args.get("msg")
    )

@app.route("/admin/aviator-control", methods=["POST"])
def admin_aviator_control():
    if not session.get("is_admin"):
        return redirect(url_for("admin_login"))
    if not db_ready:
        return redirect(url_for("admin_dashboard"))

    ref = db.reference("aviator_live")
    g = get_game_state(include_secret=True)
    action = request.form.get("action")
    preset = request.form.get("preset")
    now = time.time()

    idle_reset = {"bot_disabled_at": now} if not g["bot_enabled"] else {}

    if action == "urgent_stop":
        ref.update({"urgent_stop": True, **idle_reset})
        get_game_state(include_secret=True)
        return redirect(url_for("admin_dashboard", msg="🛑 URGENT STOP: Plane crashed immediately!"))

    elif preset:
        val = round(float(preset), 2)
        if g["phase"] == "FLYING":
            ref.update({"crash_point": val, "manual_next_crash": val, **idle_reset})
        else:
            ref.update({"manual_next_crash": val, "crash_point": val, **idle_reset})
        return redirect(url_for("admin_dashboard", msg=f"Next match crash set to {val:.2f}x!"))

    elif action == "set_custom":
        val = round(max(1.00, min(MAX_MULTIPLIER_CAP, float(request.form.get("custom_crash", 1.50)))), 2)
        if g["phase"] == "FLYING":
            ref.update({"crash_point": val, "manual_next_crash": val, **idle_reset})
        else:
            ref.update({"manual_next_crash": val, "crash_point": val, **idle_reset})
        return redirect(url_for("admin_dashboard", msg=f"Custom crash set to {val:.2f}x!"))

    elif action == "toggle_bot":
        enabled = request.form.get("bot_enabled") == "on"
        ref.update({
            "bot_enabled": enabled,
            "bot_disabled_at": 0.0 if enabled else now
        })
        return redirect(url_for("admin_dashboard", msg=f"Auto-Bot {'Enabled' if enabled else 'Disabled (16s Fail-Safe Active)'}!"))

    elif action == "set_payout_cap":
        cap = max(100, int(request.form.get("max_round_payout", DEFAULT_MAX_ROUND_PAYOUT)))
        ref.update({"max_round_payout": cap, **idle_reset})
        return redirect(url_for("admin_dashboard", msg=f"Max Round Payout Cap set to {cap} Coins!"))

    return redirect(url_for("admin_dashboard"))

@app.route("/admin/save-config", methods=["POST"])
def admin_save_config():
    if not session.get("is_admin"):
        return redirect(url_for("admin_login"))
    if db_ready:
        db.reference("app_config").set({
            "slot1_name": request.form.get("slot1_name", "AIRPAY SLOT 1").strip(),
            "notice": request.form.get("notice", "Welcome to airpay").strip()
        })
    return redirect(url_for("admin_dashboard", msg="Slot One settings saved!"))

@app.route("/admin/update-user", methods=["POST"])
def admin_update_user():
    if not session.get("is_admin"):
        return redirect(url_for("admin_login"))
    if db_ready:
        uid = request.form.get("uid")
        action = request.form.get("action")
        user_ref = db.reference(f"users/{uid}")
        if action == "balance":
            curr_u = user_ref.get() or {}
            old_bal = int(curr_u.get("balance", 0))
            new_bal = int(request.form.get("balance", 0))
            user_ref.update({"balance": new_bal})
            if new_bal > old_bal:
                log_user_coin_history(uid, new_bal - old_bal, "Admin Added Coins", "", "")
            return redirect(url_for("admin_dashboard", msg="User coins updated!"))
        elif action == "toggle_block":
            curr = user_ref.get() or {}
            user_ref.update({"blocked": not curr.get("blocked", False)})
            return redirect(url_for("admin_dashboard", msg="User ban status updated!"))
    return redirect(url_for("admin_dashboard"))

@app.route("/admin/logout")
def admin_logout():
    session.pop("is_admin", None)
    return redirect(url_for("admin_login"))

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=int(os.environ.get("PORT", 5000)))
