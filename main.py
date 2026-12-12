import os
import json
import re
import time
import random
from flask import Flask, request, jsonify, render_template_string, session, redirect, url_for
from werkzeug.security import generate_password_hash, check_password_hash
import firebase_admin
from firebase_admin import credentials, db

app = Flask(__name__, static_folder="static", static_url_path="/static")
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

# ==================== AVIATOR LIVE ENGINE & BOT ====================

BETTING_SECONDS = 25.0
CRASH_HOLD_SECONDS = 2.2

def generate_unique_bot_crash(history):
    """Generates a non-repeating realistic Aviator crash point."""
    recent = {round(float(x), 2) for x in (history or [])[:10]}
    for _ in range(40):
        r = random.random()
        if r < 0.12:
            val = round(random.uniform(1.00, 1.15), 2)
        elif r < 0.55:
            val = round(random.uniform(1.16, 2.45), 2)
        elif r < 0.85:
            val = round(random.uniform(2.46, 6.50), 2)
        else:
            val = round(random.uniform(6.51, 28.00), 2)
        if val not in recent:
            return val
    return round(random.uniform(1.20, 4.90), 2)

def compute_mult(elapsed_sec):
    m = 1.00 + (0.075 * elapsed_sec) + (0.022 * (elapsed_sec ** 2.35))
    return round(min(m, 50.00), 2)

def get_game_state():
    now = time.time()
    default_g = {
        "round_id": 1,
        "phase": "WAITING",
        "phase_start": now,
        "target_crash": 2.15,
        "bot_enabled": True,
        "manual_next_crash": 0.0,
        "force_crash_now": False,
        "last_crash": 1.00,
        "history": [1.45, 2.80, 1.05, 5.12, 1.92, 3.40, 1.18, 8.75, 2.10, 1.63]
    }
    if not db_ready:
        return default_g

    ref = db.reference("aviator_live")
    g = ref.get()
    if not g:
        ref.set(default_g)
        return default_g

    history = g.get("history") or []
    if not isinstance(history, list):
        history = list(history.values())

    phase = g.get("phase", "WAITING")
    phase_start = float(g.get("phase_start", now))
    bot_enabled = bool(g.get("bot_enabled", True))
    target_crash = float(g.get("target_crash", 2.15))
    manual_next = float(g.get("manual_next_crash", 0.0))
    force_now = bool(g.get("force_crash_now", False))
    round_id = int(g.get("round_id", 1))
    last_crash = float(g.get("last_crash", 1.00))

    changed = False

    if phase == "WAITING":
        elapsed_wait = now - phase_start
        if elapsed_wait >= BETTING_SECONDS:
            if manual_next >= 1.00:
                next_target = round(manual_next, 2)
                manual_next = 0.0
            elif bot_enabled:
                next_target = generate_unique_bot_crash(history)
            else:
                next_target = 50.00  # Admin manual control mode (waits for admin crash button)

            phase = "FLYING"
            phase_start = now
            target_crash = next_target
            force_now = False
            changed = True

    elif phase == "FLYING":
        elapsed_fly = max(0.0, now - phase_start)
        curr_mult = compute_mult(elapsed_fly)

        if force_now or curr_mult >= target_crash or curr_mult >= 50.00:
            final_crash = curr_mult if force_now else min(target_crash, 50.00)
            final_crash = round(max(1.00, final_crash), 2)
            history = ([final_crash] + [round(float(x), 2) for x in history])[:10]
            phase = "CRASHED"
            phase_start = now
            last_crash = final_crash
            force_now = False
            changed = True

    elif phase == "CRASHED":
        if (now - phase_start) >= CRASH_HOLD_SECONDS:
            phase = "WAITING"
            phase_start = now
            round_id += 1
            changed = True

    if changed:
        g.update({
            "round_id": round_id,
            "phase": phase,
            "phase_start": phase_start,
            "target_crash": target_crash,
            "bot_enabled": bot_enabled,
            "manual_next_crash": manual_next,
            "force_crash_now": force_now,
            "last_crash": last_crash,
            "history": history
        })
        ref.set(g)

    # Calculate live display values for clients
    live_mult = 1.00
    wait_rem = 0.0
    if phase == "WAITING":
        wait_rem = max(0.0, round(BETTING_SECONDS - (now - phase_start), 2))
    elif phase == "FLYING":
        live_mult = compute_mult(max(0.0, now - phase_start))
    elif phase == "CRASHED":
        live_mult = last_crash

    return {
        "round_id": round_id,
        "phase": phase,
        "wait_remaining": wait_rem,
        "live_multiplier": live_mult,
        "target_crash": target_crash,
        "bot_enabled": bot_enabled,
        "manual_next_crash": manual_next,
        "last_crash": last_crash,
        "history": history[:10]
    }

def get_config():
    base_url = request.host_url.rstrip("/") if request else "https://grow-fly.onrender.com"
    default_cfg = {
        "slot1_name": "Grow Fly Aviator",
        "slot1_url": f"{base_url}/slot1",
        "notice": "Welcome to airpay"
    }
    if not db_ready:
        return default_cfg
    try:
        cfg = db.reference("app_config").get() or {}
        if cfg.get("slot1_name"):
            default_cfg["slot1_name"] = cfg["slot1_name"]
        if cfg.get("slot1_url"):
            default_cfg["slot1_url"] = cfg["slot1_url"]
        if cfg.get("notice"):
            default_cfg["notice"] = cfg["notice"]
    except Exception:
        pass
    return default_cfg

# ==================== SLOT ONE GAME HTML (EXACT CANVAS + JOIN BUTTON) ====================

SLOT1_GAME_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
<title>Grow Fly Aviator - Slot 1</title>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    background: #0b0e14;
    color: #ffffff;
    font-family: 'Segoe UI', system-ui, sans-serif;
    min-height: 100vh;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 12px;
  }
  .history-strip {
    width: 100%;
    max-width: 420px;
    display: flex;
    gap: 6px;
    overflow-x: auto;
    padding: 6px 4px 10px;
    scrollbar-width: none;
  }
  .history-strip::-webkit-scrollbar { display: none; }
  .pill {
    flex: 0 0 auto;
    padding: 4px 10px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 800;
    background: #161d2b;
    border: 1px solid rgba(255,255,255,0.08);
  }
  .pill.low { color: #38bdf8; }
  .pill.mid { color: #c084fc; }
  .pill.high { color: #fb7185; border-color: rgba(251,113,133,0.4); }

  .slot-one-container {
    width: 100%;
    max-width: 420px;
    margin: 0 auto;
    display: flex;
    flex-direction: column;
    align-items: center;
  }
  .game-frame {
    position: relative;
    width: 100%;
    height: 460px;
    background: radial-gradient(circle at 50% 50%, #1b1c26 0%, #0b0b0f 100%);
    border: 2px solid #2c2e3e;
    border-radius: 16px;
    overflow: hidden;
    box-shadow: 0 10px 30px rgba(0,0,0,0.7);
  }
  #aviatorCanvas {
    display: block;
    width: 100%;
    height: 100%;
  }
  .join-bar {
    width: 100%;
    margin-top: 12px;
  }
  .btn-join {
    width: 100%;
    padding: 14px;
    background: #28a745;
    border: none;
    border-radius: 12px;
    color: #ffffff;
    font-size: 18px;
    font-weight: 800;
    letter-spacing: 1px;
    cursor: pointer;
    box-shadow: 0 4px 15px rgba(40, 167, 69, 0.4);
  }
  .btn-join:active {
    transform: scale(0.98);
  }
  .btn-join.joined {
    background: #eab308;
    color: #0b0e14;
    box-shadow: 0 4px 15px rgba(234, 179, 8, 0.4);
  }
</style>
</head>
<body>

<div class="history-strip" id="historyStrip"></div>

<div class="slot-one-container">
  <div class="game-frame">
    <canvas id="aviatorCanvas"></canvas>
  </div>

  <!-- Only Single JOIN Button -->
  <div class="join-bar">
    <button id="joinBtn" class="btn-join" onclick="handleJoinClick()">JOIN</button>
  </div>
</div>

<script>
  const canvas = document.getElementById("aviatorCanvas");
  const ctx = canvas.getContext("2d");
  const joinBtn = document.getElementById("joinBtn");
  const historyStrip = document.getElementById("historyStrip");

  function resizeCanvas() {
    const rect = canvas.parentElement.getBoundingClientRect();
    canvas.width = rect.width * 2;
    canvas.height = rect.height * 2;
    ctx.setTransform(2, 0, 0, 2, 0, 0);
  }
  resizeCanvas();
  window.addEventListener("resize", resizeCanvas);

  // Load 3 Plane Frames from Flask /static/ folder
  const planeFrames = [new Image(), new Image(), new Image()];
  planeFrames[0].src = "/static/plane1.png";
  planeFrames[1].src = "/static/plane2.png";
  planeFrames[2].src = "/static/plane3.png";

  function getCurrentPlaneFrame(now) {
    const sequence = [0, 1, 2, 1];
    const idx = sequence[Math.floor(now / 55) % sequence.length];
    return planeFrames[idx];
  }

  let state = "WAITING"; // WAITING, FLYING, CRASHED
  let multiplier = 1.00;
  const MAX_MULTIPLIER = 50.00;
  let startTime = 0;
  let crashFlyOutX = 0;
  let crashFlyOutY = 0;
  let pulseAngle = 0;

  const BETTING_DURATION = 25;
  let waitStartTime = performance.now();
  let crashTimeout = null;
  let currentRoundId = -1;
  let hasJoined = false;

  const PAD_LEFT = 42;
  const PAD_RIGHT = 25;
  const PAD_TOP = 30;
  const PAD_BOTTOM = 42;

  function renderHistory(list) {
    if (!Array.isArray(list)) return;
    historyStrip.innerHTML = list.map(v => {
      const num = parseFloat(v);
      const cls = num < 2.0 ? "low" : (num < 5.0 ? "mid" : "high");
      return `<span class="pill ${cls}">${num.toFixed(2)}x</span>`;
    }).join("");
  }

  function handleJoinClick() {
    if (hasJoined) return;
    hasJoined = true;
    joinBtn.classList.add("joined");
    joinBtn.innerText = state === "WAITING" ? "JOINED (NEXT ROUND)" : "JOINED FOR NEXT";
  }

  function startRound() {
    if (crashTimeout) clearTimeout(crashTimeout);
    state = "FLYING";
    multiplier = 1.00;
    startTime = performance.now();
    crashFlyOutX = 0;
    crashFlyOutY = 0;
  }

  function startBettingTimer(remSec = BETTING_DURATION) {
    state = "WAITING";
    multiplier = 1.00;
    waitStartTime = performance.now() - ((BETTING_DURATION - remSec) * 1000);
  }

  function triggerServerCrash(exactCrashValue = null) {
    if (state === "CRASHED") return;
    if (exactCrashValue !== null) {
      multiplier = parseFloat(exactCrashValue);
    }
    state = "CRASHED";
    hasJoined = false;
    joinBtn.classList.remove("joined");
    joinBtn.innerText = "JOIN";

    if (crashTimeout) clearTimeout(crashTimeout);
    crashTimeout = setTimeout(() => {
      startBettingTimer(BETTING_DURATION);
    }, 2200);
  }

  // Poll server state every 450ms for instant Admin/Bot crashes & 10-round history
  async function syncServer() {
    try {
      const res = await fetch("/api/aviator/state");
      const data = await res.json();
      if (!data.success) return;
      const g = data.game;
      renderHistory(g.history);

      if (currentRoundId === -1) {
        currentRoundId = g.round_id;
        if (g.phase === "WAITING") {
          startBettingTimer(g.wait_remaining);
        } else if (g.phase === "FLYING") {
          state = "FLYING";
          multiplier = g.live_multiplier;
          startTime = performance.now() - 1500;
        } else {
          triggerServerCrash(g.last_crash);
        }
        return;
      }

      if (g.phase === "CRASHED" && state !== "CRASHED") {
        triggerServerCrash(g.last_crash);
      } else if (g.phase === "FLYING" && state === "WAITING") {
        startRound();
      } else if (g.phase === "WAITING" && g.round_id !== currentRoundId) {
        currentRoundId = g.round_id;
        startBettingTimer(g.wait_remaining);
      }
    } catch (e) {}
  }
  setInterval(syncServer, 450);
  syncServer();

  function draw(now) {
    const W = canvas.width / 2;
    const H = canvas.height / 2;
    ctx.clearRect(0, 0, W, H);

    const graphW = W - PAD_LEFT - PAD_RIGHT;
    const graphH = H - PAD_TOP - PAD_BOTTOM;
    const originX = PAD_LEFT;
    const originY = H - PAD_BOTTOM;

    pulseAngle += 0.004;
    ctx.save();
    ctx.translate(originX, originY);
    ctx.rotate(pulseAngle);
    for (let i = 0; i < 24; i++) {
      ctx.rotate((Math.PI * 2) / 24);
      ctx.fillStyle = i % 2 === 0 ? "rgba(255, 255, 255, 0.015)" : "transparent";
      ctx.beginPath();
      ctx.moveTo(0, 0);
      ctx.lineTo(1000, -35);
      ctx.lineTo(1000, 35);
      ctx.closePath();
      ctx.fill();
    }
    ctx.restore();

    ctx.strokeStyle = "#2e3142";
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.moveTo(originX, PAD_TOP);
    ctx.lineTo(originX, originY);
    ctx.lineTo(W - PAD_RIGHT, originY);
    ctx.stroke();

    if (state === "FLYING") {
      const elapsedSec = (now - startTime) / 1000;
      multiplier = 1.00 + (0.075 * elapsedSec) + (0.022 * Math.pow(elapsedSec, 2.35));
      if (multiplier >= MAX_MULTIPLIER) {
        multiplier = MAX_MULTIPLIER;
        triggerServerCrash(50.00);
      }
    }

    drawBottomScale(originX, originY, graphW, multiplier);
    drawLeftScale(originX, originY, graphH, multiplier);

    const progress = Math.min((multiplier - 1) / 3.5, 1);
    const wave = state === "FLYING" ? Math.sin(now / 260) * 8 : 0;

    let endX = originX + graphW * (0.12 + progress * 0.72);
    let endY = originY - graphH * (0.10 + Math.pow(progress, 1.25) * 0.72) + wave;

    if (state === "CRASHED") {
      crashFlyOutX += 14;
      crashFlyOutY -= 9;
      endX += crashFlyOutX;
      endY += crashFlyOutY;
    }

    if (state === "FLYING") {
      const cpX = originX + (endX - originX) * 0.55;
      const cpY = originY - (originY - endY) * 0.15;

      const grad = ctx.createLinearGradient(0, endY, 0, originY);
      grad.addColorStop(0, "rgba(229, 25, 55, 0.42)");
      grad.addColorStop(1, "rgba(229, 25, 55, 0.02)");

      ctx.beginPath();
      ctx.moveTo(originX, originY);
      ctx.quadraticCurveTo(cpX, cpY, endX, endY);
      ctx.lineTo(endX, originY);
      ctx.closePath();
      ctx.fillStyle = grad;
      ctx.fill();

      ctx.beginPath();
      ctx.moveTo(originX, originY);
      ctx.quadraticCurveTo(cpX, cpY, endX, endY);
      ctx.strokeStyle = "#ff1e42";
      ctx.lineWidth = 4;
      ctx.shadowColor = "#ff1e42";
      ctx.shadowBlur = 12;
      ctx.stroke();
      ctx.shadowBlur = 0;
    }

    const activePlane = getCurrentPlaneFrame(now);

    if (state === "FLYING" || (state === "CRASHED" && endX < W + 120)) {
      ctx.save();
      ctx.translate(endX, endY);
      const tilt = state === "CRASHED" ? -0.45 : -0.22 + (wave * 0.008);
      ctx.rotate(tilt);

      const planeW = 82;
      const planeH = 82;
      if (activePlane.complete && activePlane.naturalWidth > 0) {
        ctx.drawImage(activePlane, -planeW * 0.35, -planeH * 0.58, planeW, planeH);
      }
      ctx.restore();
    }

    ctx.textAlign = "center";
    ctx.textBaseline = "middle";

    if (state === "WAITING") {
      const elapsedWait = (now - waitStartTime) / 1000;
      const remaining = Math.max(0, BETTING_DURATION - elapsedWait);

      if (activePlane.complete && activePlane.naturalWidth > 0) {
        ctx.drawImage(activePlane, originX + 10, originY - 62, 68, 68);
      }

      ctx.fillStyle = "#ffffff";
      ctx.font = "800 54px 'Segoe UI', sans-serif";
      ctx.fillText(Math.ceil(remaining) + "s", W / 2, H * 0.36);

      ctx.fillStyle = "#ffffff";
      ctx.font = "800 22px 'Segoe UI', sans-serif";
      ctx.fillText("LETS BET NOW!", W / 2, H * 0.46);

      const barW = 200;
      const barH = 6;
      const barX = (W - barW) / 2;
      const barY = H * 0.52;
      ctx.fillStyle = "rgba(255, 255, 255, 0.2)";
      ctx.fillRect(barX, barY, barW, barH);
      ctx.fillStyle = "#ffffff";
      ctx.fillRect(barX, barY, barW * (remaining / BETTING_DURATION), barH);

      if (remaining <= 0) {
        startRound();
      }

    } else if (state === "FLYING") {
      ctx.fillStyle = "#ffffff";
      ctx.font = "800 54px 'Segoe UI', sans-serif";
      ctx.fillText(multiplier.toFixed(2) + "x", W / 2, H * 0.36);

    } else if (state === "CRASHED") {
      ctx.fillStyle = "#ff1e42";
      ctx.font = "800 28px 'Segoe UI', sans-serif";
      ctx.fillText("FLEW AWAY!", W / 2, H * 0.30);
      ctx.font = "800 52px 'Segoe UI', sans-serif";
      ctx.fillText(multiplier.toFixed(2) + "x", W / 2, H * 0.39);
    }

    requestAnimationFrame(draw);
  }

  function drawBottomScale(originX, originY, graphW, currentMult) {
    ctx.font = "600 11px 'Segoe UI', sans-serif";
    ctx.textAlign = "center";

    const windowSpan = Math.max(2.0, currentMult * 0.65);
    const minVal = Math.max(1.0, currentMult - windowSpan * 0.75);
    const maxVal = minVal + windowSpan;

    let step = 0.5;
    if (windowSpan > 5) step = 1;
    if (windowSpan > 12) step = 2;
    if (windowSpan > 25) step = 5;

    const firstTick = Math.ceil(minVal / (step / 5)) * (step / 5);

    for (let v = firstTick; v <= maxVal; v += step / 5) {
      const val = Math.round(v * 100) / 100;
      const ratio = (val - minVal) / windowSpan;
      const x = originX + ratio * graphW;

      if (x < originX || x > originX + graphW) continue;

      const isMajor = Math.abs((val / step) - Math.round(val / step)) < 0.01;

      ctx.strokeStyle = isMajor ? "#7d8299" : "#3a3e52";
      ctx.lineWidth = isMajor ? 1.5 : 1;
      ctx.beginPath();
      ctx.moveTo(x, originY);
      ctx.lineTo(x, originY + (isMajor ? 7 : 4));
      ctx.stroke();

      if (isMajor) {
        ctx.fillStyle = "#9ca3af";
        const label = Number.isInteger(val) ? val + "x" : val.toFixed(1) + "x";
        ctx.fillText(label, x, originY + 20);
      }
    }
  }

  function drawLeftScale(originX, originY, graphH, currentMult) {
    const offset = ((currentMult - 1) * 45) % 35;
    ctx.fillStyle = "#52b7ff";
    for (let y = originY - offset; y > PAD_TOP; y -= 35) {
      ctx.beginPath();
      ctx.arc(originX - 8, y, 2.2, 0, Math.PI * 2);
      ctx.fill();
    }
  }

  startBettingTimer();
  requestAnimationFrame(draw);
</script>
</body>
</html>
"""

# ==================== PUBLIC & APP API ROUTES ====================

@app.route("/", methods=["GET"])
def home():
    return redirect(url_for("admin_login"))

@app.route("/slot1", methods=["GET"])
def slot1_page():
    return render_template_string(SLOT1_GAME_HTML)

@app.route("/api/aviator/state", methods=["GET"])
def api_aviator_state():
    return jsonify({"success": True, "game": get_game_state()})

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

# ==================== ADMIN PANEL WEBSITE (SLOT 1 CRASH + BOT + 10 HISTORY) ====================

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
  body { background:#0b0e14; color:#fff; font-family:system-ui,sans-serif; margin:0; padding:16px; }
  .topbar { display:flex; justify-content:space-between; align-items:center; margin-bottom:16px; }
  .topbar h1 { font-size:20px; margin:0; color:#ffd600; }
  .logout { color:#f87171; text-decoration:none; font-weight:700; font-size:14px; }
  .card { background:#161d2b; padding:18px; border-radius:18px; margin-bottom:18px; border:1px solid rgba(255,255,255,0.08); }
  .card h2 { margin:0 0 12px; font-size:17px; color:#fff; display:flex; justify-content:space-between; align-items:center; }
  .live-box { background:#0f172a; padding:14px; border-radius:14px; border:1px solid #1e293b; text-align:center; margin-bottom:14px; }
  .live-mult { font-size:32px; font-weight:900; color:#00e5ff; }
  .live-phase { font-size:12px; color:#94a3b8; text-transform:uppercase; letter-spacing:1px; }
  .preset-grid { display:grid; grid-template-columns:repeat(4, 1fr); gap:8px; margin-bottom:12px; }
  .btn { padding:11px 12px; border-radius:10px; border:none; font-weight:800; cursor:pointer; font-size:13px; }
  .btn-crash { background:#ef4444; color:#fff; width:100%; font-size:15px; margin-bottom:12px; }
  .btn-preset { background:#1e293b; color:#ffd600; border:1px solid #334155; }
  .btn-yellow { background:#ffd600; color:#0b0e14; width:100%; }
  .btn-cyan { background:#00e5ff; color:#0b0e14; }
  .btn-red { background:#ef4444; color:#fff; }
  label { display:block; font-size:13px; color:#94a3b8; margin-bottom:6px; }
  input[type=text], input[type=number] { width:100%; box-sizing:border-box; padding:11px; border-radius:10px; border:1px solid #334155; background:#0f172a; color:#fff; margin-bottom:12px; font-size:14px; }
  .bot-row { display:flex; align-items:center; justify-content:space-between; background:#0f172a; padding:12px 14px; border-radius:12px; margin-bottom:12px; border:1px solid #1e293b; }
  .bot-row input[type=checkbox] { width:22px; height:22px; accent-color:#28a745; }
  .hist-wrap { display:flex; flex-wrap:wrap; gap:6px; }
  .hist-pill { background:#0f172a; padding:6px 10px; border-radius:999px; font-size:12px; font-weight:800; color:#38bdf8; border:1px solid #1e293b; }
  .user-item { background:#0f172a; padding:14px; border-radius:12px; margin-bottom:10px; border:1px solid #1e293b; }
  .user-head { display:flex; justify-content:space-between; font-weight:700; margin-bottom:4px; }
  .user-sub { font-size:13px; color:#94a3b8; margin-bottom:10px; }
  .row { display:flex; gap:8px; align-items:center; }
  .row input { margin-bottom:0; }
  .msg { background:#065f46; color:#34d399; padding:12px; border-radius:10px; margin-bottom:14px; font-size:14px; }
</style>
</head>
<body>
  <div class="topbar">
    <h1>airpay Slot 1 Admin</h1>
    <a href="/admin/logout" class="logout">Logout</a>
  </div>

  {% if msg %}<div class="msg">{{ msg }}</div>{% endif %}

  <!-- SLOT 1 LIVE PLANE & CRASH CONTROL -->
  <div class="card">
    <h2>
      <span>Slot One Live Plane Control</span>
      <a href="/slot1" target="_blank" style="font-size:12px;color:#00e5ff;text-decoration:none;">Open Game ↗</a>
    </h2>

    <div class="live-box">
      <div class="live-phase" id="livePhase">{{ game.phase }}</div>
      <div class="live-mult" id="liveMult">{{ "%.2f"|format(game.live_multiplier) }}x</div>
      <div style="font-size:12px;color:#94a3b8;margin-top:4px;">Next Target: <b style="color:#ffd600;">{{ "%.2f"|format(game.target_crash) }}x</b></div>
    </div>

    <!-- Instant Crash Now Button -->
    <form method="POST" action="/admin/aviator-control">
      <button type="submit" name="action" value="crash_now" class="btn btn-crash">💥 SERVER CRASH NOW!</button>
    </form>

    <!-- Preset Crash Multipliers -->
    <label>Set Exact Crash Multiplier (Next / Active Round)</label>
    <form method="POST" action="/admin/aviator-control" class="preset-grid">
      <button type="submit" name="preset" value="1.00" class="btn btn-preset">1.00x</button>
      <button type="submit" name="preset" value="1.56" class="btn btn-preset">1.56x</button>
      <button type="submit" name="preset" value="3.57" class="btn btn-preset">3.57x</button>
      <button type="submit" name="preset" value="4.50" class="btn btn-preset">4.50x</button>
    </form>

    <form method="POST" action="/admin/aviator-control" class="row" style="margin-bottom:14px;">
      <input type="number" step="0.01" min="1.00" max="50.00" name="custom_crash" placeholder="Custom e.g. 2.75" required>
      <button type="submit" name="action" value="set_custom" class="btn btn-cyan">Set Crash</button>
    </form>

    <!-- Auto-Bot Checkbox (Unique Non-Repeating Random Crashes) -->
    <form method="POST" action="/admin/aviator-control" class="bot-row">
      <div>
        <div style="font-weight:700;font-size:14px;">🤖 Auto-Bot Mode (Random Non-Repeating)</div>
        <div style="font-size:12px;color:#94a3b8;">Tick karne par bot har baar alag random number par crash karega</div>
      </div>
      <input type="hidden" name="action" value="toggle_bot">
      <input type="checkbox" name="bot_enabled" onchange="this.form.submit()" {{ 'checked' if game.bot_enabled else '' }}>
    </form>

    <!-- Last 10 Rounds History -->
    <label>Last 10 Rounds Record</label>
    <div class="hist-wrap" id="adminHist">
      {% for h in game.history %}
      <span class="hist-pill">{{ "%.2f"|format(h) }}x</span>
      {% endfor %}
    </div>
  </div>

  <!-- SLOT 1 CONFIG -->
  <div class="card">
    <h2>Slot One Settings</h2>
    <form method="POST" action="/admin/save-config">
      <label>Slot 1 Title</label>
      <input type="text" name="slot1_name" value="{{ config.slot1_name }}">
      <label>Slot 1 Game URL</label>
      <input type="text" name="slot1_url" value="{{ config.slot1_url }}">
      <label>App Notice</label>
      <input type="text" name="notice" value="{{ config.notice }}">
      <button type="submit" class="btn btn-yellow">Save Slot One Settings</button>
    </form>
  </div>

  <!-- REGISTERED USERS -->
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

<script>
  setInterval(async () => {
    try {
      const r = await fetch("/api/aviator/state");
      const d = await r.json();
      if (!d.success) return;
      const g = d.game;
      document.getElementById("livePhase").innerText = g.phase + (g.phase === "WAITING" ? ` (${Math.ceil(g.wait_remaining)}s)` : "");
      document.getElementById("liveMult").innerText = parseFloat(g.live_multiplier).toFixed(2) + "x";
      document.getElementById("adminHist").innerHTML = (g.history || []).map(x => `<span class="hist-pill">${parseFloat(x).toFixed(2)}x</span>`).join("");
    } catch(e) {}
  }, 800);
</script>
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
    if db_ready:
        try:
            users = db.reference("users").get() or {}
        except Exception:
            pass
    return render_template_string(
        ADMIN_DASHBOARD_HTML,
        config=get_config(),
        game=get_game_state(),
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
    g = get_game_state()
    action = request.form.get("action")
    preset = request.form.get("preset")

    if action == "crash_now":
        ref.update({"force_crash_now": True})
        get_game_state()
        return redirect(url_for("admin_dashboard", msg="Plane crashed immediately!"))

    elif preset:
        val = round(float(preset), 2)
        if g["phase"] == "FLYING":
            ref.update({"target_crash": val, "manual_next_crash": val})
        else:
            ref.update({"manual_next_crash": val})
        return redirect(url_for("admin_dashboard", msg=f"Crash point set to {val:.2f}x!"))

    elif action == "set_custom":
        val = round(max(1.00, min(50.00, float(request.form.get("custom_crash", 1.50)))), 2)
        if g["phase"] == "FLYING":
            ref.update({"target_crash": val, "manual_next_crash": val})
        else:
            ref.update({"manual_next_crash": val})
        return redirect(url_for("admin_dashboard", msg=f"Custom crash set to {val:.2f}x!"))

    elif action == "toggle_bot":
        enabled = request.form.get("bot_enabled") == "on"
        ref.update({"bot_enabled": enabled})
        return redirect(url_for("admin_dashboard", msg=f"Auto-Bot {'Enabled' if enabled else 'Disabled'}!"))

    return redirect(url_for("admin_dashboard"))

@app.route("/admin/save-config", methods=["POST"])
def admin_save_config():
    if not session.get("is_admin"):
        return redirect(url_for("admin_login"))
    if db_ready:
        db.reference("app_config").set({
            "slot1_name": request.form.get("slot1_name", "Grow Fly Aviator").strip(),
            "slot1_url": request.form.get("slot1_url", "https://grow-fly.onrender.com/slot1").strip(),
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
