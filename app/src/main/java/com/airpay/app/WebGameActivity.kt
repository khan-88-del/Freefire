package com.airpay.app

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity

class WebGameActivity : AppCompatActivity() {
    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this)
        setContentView(webView)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
        }
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()

        val gameHtml = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
<title>Grow Fly Aviator</title>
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
    padding: 14px 12px;
  }
  .history-strip {
    width: 100%;
    max-width: 420px;
    display: flex;
    gap: 6px;
    overflow-x: auto;
    padding: 4px 2px 10px;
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
  const API_BASE = "https://grow-fly.onrender.com";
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

  // Load 3 Plane Frames directly from local Android assets
  const planeFrames = [new Image(), new Image(), new Image()];
  planeFrames[0].src = "file:///android_asset/plane1.png";
  planeFrames[1].src = "file:///android_asset/plane2.png";
  planeFrames[2].src = "file:///android_asset/plane3.png";

  function getCurrentPlaneFrame(now) {
    const sequence = [0, 1, 2, 1];
    const idx = sequence[Math.floor(now / 55) % sequence.length];
    return planeFrames[idx];
  }

  let state = "WAITING";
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

  async function syncServer() {
    try {
      const res = await fetch(API_BASE + "/api/aviator/state");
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
          startTime = performance.now() - 1200;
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
        """.trimIndent()

        webView.loadDataWithBaseURL("https://grow-fly.onrender.com/", gameHtml, "text/html", "UTF-8", null)
    }

    override fun onBackPressed() {
        if (this::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
