import os
import json
import re
import base64
from flask import Flask, request, jsonify, render_template_string, session, redirect, url_for
from werkzeug.security import generate_password_hash, check_password_hash
import firebase_admin
from firebase_admin import credentials, db

app = Flask(__name__)
app.secret_key = os.environ.get("SECRET_KEY", "airpay-growfly-super-secret-2026")
ADMIN_PASSWORD = os.environ.get("ADMIN_PASS", "admin123")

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

def get_config():
    default_cfg = {
        "slot1_name": "airpay slot 1",
        "slot1_url": "",
        "slot2_name": "airpay slot 2",
        "slot2_url": "",
        "notice": "Welcome to airpay",
        "maintenance": False
    }
    if not db_ready:
        return default_cfg
    try:
        cfg = db.reference("app_config").get() or {}
        default_cfg.update(cfg)
    except Exception:
        pass
    return default_cfg

@app.route("/", methods=["GET"])
def home():
    return redirect(url_for("admin_login"))


@app.route("/api/user/<uid>", methods=["GET"])
def api_user_sync(uid):
    if not db_ready:
        return jsonify({"success": False}), 500
    u = db.reference(f"users/{uid}").get()
    if not u:
        return jsonify({"success": False, "deleted": True}), 404
    return jsonify({
        "success": True,
        "user": {
            "uid": uid,
            "name": u.get("name", "User"),
            "balance": u.get("balance", 0),
            "blocked": u.get("blocked", False)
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
        return jsonify({"success": False, "message": "Sahi Name, Email aur 10-digit Mobile Number dalein"}), 400
    if not re.fullmatch(r"\d{6}", password):
        return jsonify({"success": False, "message": "Password exact 6 digits ka hona chahiye"}), 400

    users_ref = db.reference("users")
    all_users = users_ref.get() or {}

    for uid, u in all_users.items():
        if u.get("email") == email:
            return jsonify({"success": False, "message": "Ye Email pehle se registered hai"}), 409
        if u.get("phone") == phone:
            return jsonify({"success": False, "message": "Ye Mobile Number pehle se registered hai"}), 409

    new_user = users_ref.push({
        "name": name,
        "email": email,
        "phone": phone,
        "password_hash": generate_password_hash(password),
        "balance": 0,
        "blocked": False
    })

    return jsonify({
        "success": True,
        "message": "Registration successful",
        "user": {"uid": new_user.key, "name": name, "email": email, "phone": phone, "balance": 0},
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
        return jsonify({"success": False, "message": "Email/Number aur Password dalein"}), 400

    clean_phone = re.sub(r"\D", "", identifier)[-10:]
    users_ref = db.reference("users")
    all_users = users_ref.get() or {}

    for uid, u in all_users.items():
        if u.get("email") == identifier or (len(clean_phone) == 10 and u.get("phone") == clean_phone):
            if u.get("blocked", False):
                return jsonify({"success": False, "message": "Aapka account Admin dwara block kiya gaya hai"}), 403
            if check_password_hash(u.get("password_hash", ""), password):
                return jsonify({
                    "success": True,
                    "message": "Login successful",
                    "user": {
                        "uid": uid,
                        "name": u.get("name"),
                        "email": u.get("email"),
                        "phone": u.get("phone"),
                        "balance": u.get("balance", 0)
                    },
                    "config": get_config()
                }), 200
            else:
                return jsonify({"success": False, "message": "Galat Password"}), 401

    return jsonify({"success": False, "message": "Account nahi mila, pehle Register karein"}), 404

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
  <p>Enter Admin Password (default: admin123)</p>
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
<title>airpay Control Center</title>
<style>
  body { background:#0b0e14; color:#fff; font-family:system-ui,sans-serif; margin:0; padding:18px; }
  .topbar { display:flex; justify-content:space-between; align-items:center; margin-bottom:20px; }
  .topbar h1 { font-size:22px; margin:0; color:#ffd600; }
  .logout { color:#f87171; text-decoration:none; font-weight:600; font-size:14px; }
  .stats { display:grid; grid-template-columns:repeat(2,1fr); gap:12px; margin-bottom:20px; }
  .stat-box { background:#161d2b; padding:16px; border-radius:16px; border:1px solid rgba(255,255,255,0.08); }
  .stat-box span { color:#94a3b8; font-size:12px; }
  .stat-box h3 { margin:6px 0 0; font-size:20px; color:#00e5ff; }
  .card { background:#161d2b; padding:20px; border-radius:18px; margin-bottom:20px; border:1px solid rgba(255,255,255,0.08); }
  .card h2 { margin:0 0 14px; font-size:18px; color:#fff; }
  label { display:block; font-size:13px; color:#94a3b8; margin-bottom:6px; }
  input[type=text], input[type=number] { width:100%; box-sizing:border-box; padding:12px; border-radius:10px; border:1px solid #334155; background:#0f172a; color:#fff; margin-bottom:14px; font-size:14px; }
  .btn { padding:12px 18px; border-radius:10px; border:none; font-weight:700; cursor:pointer; font-size:14px; }
  .btn-yellow { background:#ffd600; color:#0b0e14; width:100%; }
  .btn-cyan { background:#00e5ff; color:#0b0e14; }
  .btn-red { background:#ef4444; color:#fff; }
  .user-item { background:#0f172a; padding:14px; border-radius:12px; margin-bottom:10px; border:1px solid #1e293b; }
  .user-head { display:flex; justify-content:space-between; font-weight:700; margin-bottom:4px; }
  .user-sub { font-size:13px; color:#94a3b8; margin-bottom:10px; }
  .row { display:flex; gap:8px; align-items:center; }
  .row input { margin-bottom:0; }
  .msg { background:#065f46; color:#34d399; padding:12px; border-radius:10px; margin-bottom:16px; font-size:14px; }
  .warn { background:#7f1d1d; color:#fca5a5; padding:12px; border-radius:10px; margin-bottom:16px; font-size:13px; }
</style>
</head>
<body>
  <div class="topbar">
    <h1>airpay Admin Panel</h1>
    <a href="/admin/logout" class="logout">Logout</a>
  </div>

  {% if db_error %}<div class="warn">{{ db_error }}</div>{% endif %}
  {% if msg %}<div class="msg">{{ msg }}</div>{% endif %}

  <div class="stats">
    <div class="stat-box"><span>Total Registered Users</span><h3>{{ users|length }}</h3></div>
    <div class="stat-box"><span>Firebase Status</span><h3 style="color:{{ '#34d399' if db_ready else '#f87171' }};">{{ 'Connected' if db_ready else 'Error' }}</h3></div>
  </div>

  <div class="card">
    <h2>App Slot & Control Settings</h2>
    <form method="POST" action="/admin/save-config">
      <label>Slot 1 Title</label>
      <input type="text" name="slot1_name" value="{{ config.slot1_name }}">
      <label>Slot 1 Game / Web URL</label>
      <input type="text" name="slot1_url" value="{{ config.slot1_url }}" placeholder="https://...">

      <label>Slot 2 Title</label>
      <input type="text" name="slot2_name" value="{{ config.slot2_name }}">
      <label>Slot 2 Game / Web URL</label>
      <input type="text" name="slot2_url" value="{{ config.slot2_url }}" placeholder="https://...">

      <label>App Top Notice Banner</label>
      <input type="text" name="notice" value="{{ config.notice }}">

      <button type="submit" class="btn btn-yellow">Save & Sync to App</button>
    </form>
  </div>

  <div class="card">
    <h2>Registered Users ({{ users|length }})</h2>
    {% for uid, u in users.items() %}
    <div class="user-item">
      <div class="user-head">
        <span>{{ u.name }}</span>
        <span style="color:#ffd600;">₹{{ u.balance or 0 }}</span>
      </div>
      <div class="user-sub">{{ u.email }} • {{ u.phone }}</div>
      <form class="row" method="POST" action="/admin/update-user">
        <input type="hidden" name="uid" value="{{ uid }}">
        <input type="number" name="balance" value="{{ u.balance or 0 }}" placeholder="Balance">
        <button type="submit" name="action" value="balance" class="btn btn-cyan">Set ₹</button>
        <button type="submit" name="action" value="toggle_block" class="btn btn-red">
          {{ 'Unblock' if u.blocked else 'Block' }}
        </button>
      </form>
    </div>
    {% else %}
    <p style="color:#64748b; font-size:14px;">Abhi koi user registered nahi hai.</p>
    {% endfor %}
  </div>
</body>
</html>
"""

@app.route("/admin", methods=["GET", "POST"])
def admin_login():
    if session.get("is_admin"):
        return redirect(url_for("admin_dashboard"))
    error = None
    if request.method == "POST":
        if request.form.get("password") == ADMIN_PASSWORD:
            session["is_admin"] = True
            return redirect(url_for("admin_dashboard"))
        error = "Galat Admin Password"
    return render_template_string(ADMIN_LOGIN_HTML, error=error)

@app.route("/admin/dashboard")
def admin_dashboard():
    if not session.get("is_admin"):
        return redirect(url_for("admin_login"))
    users = {}
    err = db_error
    if db_ready:
        try:
            users = db.reference("users").get() or {}
        except Exception as e:
            err = str(e)
    return render_template_string(
        ADMIN_DASHBOARD_HTML,
        config=get_config(),
        users=users,
        db_ready=db_ready,
        db_error=err,
        msg=request.args.get("msg")
    )

@app.route("/admin/save-config", methods=["POST"])
def admin_save_config():
    if not session.get("is_admin"):
        return redirect(url_for("admin_login"))
    if not db_ready:
        return redirect(url_for("admin_dashboard", msg="Firebase error!"))
    try:
        db.reference("app_config").set({
            "slot1_name": request.form.get("slot1_name", "airpay slot 1"),
            "slot1_url": request.form.get("slot1_url", "").strip(),
            "slot2_name": request.form.get("slot2_name", "airpay slot 2"),
            "slot2_url": request.form.get("slot2_url", "").strip(),
            "notice": request.form.get("notice", "Welcome to airpay").strip()
        })
        return redirect(url_for("admin_dashboard", msg="Settings updated & synced to Android App!"))
    except Exception as e:
        return redirect(url_for("admin_dashboard", msg=f"Error: {str(e)}"))

@app.route("/admin/update-user", methods=["POST"])
def admin_update_user():
    if not session.get("is_admin"):
        return redirect(url_for("admin_login"))
    if not db_ready:
        return redirect(url_for("admin_dashboard"))
    uid = request.form.get("uid")
    action = request.form.get("action")
    user_ref = db.reference(f"users/{uid}")
    if action == "balance":
        user_ref.update({"balance": int(request.form.get("balance", 0))})
        return redirect(url_for("admin_dashboard", msg="User balance updated!"))
    elif action == "toggle_block":
        curr = user_ref.get() or {}
        user_ref.update({"blocked": not curr.get("blocked", False)})
        return redirect(url_for("admin_dashboard", msg="User status changed!"))
    return redirect(url_for("admin_dashboard"))

@app.route("/admin/logout")
def admin_logout():
    session.pop("is_admin", None)
    return redirect(url_for("admin_login"))

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=int(os.environ.get("PORT", 5000)))
