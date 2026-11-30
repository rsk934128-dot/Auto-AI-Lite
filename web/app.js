(() => {
  const RELAY_HTTP_BASE = "https://ntfy.sh";
  const RELAY_WS_BASE = "wss://ntfy.sh";
  const STORAGE_KEY = "auto_ai_lite_pairing_code";
  const LANG_STORAGE_KEY = "auto_ai_lite_web_lang";

  const I18N = {
    bn: {
      brandSubtitle: "ওয়েবসাইট থেকে লাইভ অ্যান্ড্রয়েড অ্যাপ কন্ট্রোল করুন",
      pairTitle: "অ্যান্ড্রয়েড অ্যাপ পেয়ার করুন (End-to-End Encrypted)",
      pairHint: "আপনার ফোনের Auto AI Lite অ্যাপের হোম স্ক্রিন থেকে 'ওয়েব পেয়ারিং কোড' কপি করে এখানে বসান।",
      connectBtn: "সংযুক্ত করুন",
      disconnectBtn: "বিচ্ছিন্ন",
      telemetryTitle: "ফোনের লাইভ অবস্থা",
      syncBtn: "রিফ্রেশ",
      deviceLabel: "ডিভাইস",
      orbLabel: "ফ্লোটিং অর্ভ",
      aiLabel: "AI ইঞ্জিন",
      projLabel: "স্ক্রিন ক্যাপচার",
      langLabel: "অ্যাপের ভাষা",
      ttsLabel: "অটো ভয়েস",
      batteryLabel: "ব্যাটারি",
      cpuLabel: "সিপিইউ লোড",
      chartTitle: "রিয়েল-টাইম ব্যাটারি ও সিপিইউ গ্রাফ",
      chartSubtitle: "Recharts লাইভ টেলিমেট্রি (প্রতি ৪ সেকেন্ডে আপডেট)",
      controlsTitle: "রিমোট কন্ট্রোল প্যানেল",
      zeroBillTag: "ফ্রি হাইব্রিড",
      startOrb: "ফ্লোটিং অর্ভ চালু করুন",
      stopOrb: "অর্ভ বন্ধ করুন",
      resumeAi: "AI চালু (ON)",
      pauseAi: "AI বিরতি (OFF)",
      toggleSpeak: "অটো-ভয়েস টগল",
      openApp: "ফোনে অ্যাপ খুলুন",
      scanLabel: "ফোনের স্ক্রিন রিমোট স্ক্যান করুন (AI ভিশন)",
      scanBtn: "স্ক্রিন স্ক্যান",
      speakLabel: "ফোনের স্পিকারে ভয়েস মেসেজ পাঠান (TTS)",
      speakBtn: "বলুন",
      analysisTitle: "ফোনের সর্বশেষ স্ক্রিন / চার্ট বিশ্লেষণ",
      analysisEmpty: "ফোনে বা এখান থেকে 'স্ক্রিন স্ক্যান' চালালে ক্যান্ডেলস্টিক, বায়ার/সেলার শক্তি ও এআই সারসংক্ষেপ এখানে লাইভ দেখাবে।",
      paperBuyBtn: "পেপার BUY ($100)",
      paperSellBtn: "পেপার SELL ($100)",
      paperTitle: "পেপার অটো বাই/সেল ট্রেডিং",
      paperSubtitle: "স্ক্রিন স্ক্যান সিগন্যাল অনুযায়ী অটো ভার্চুয়াল অর্ডার ($100)",
      paperBalanceLabel: "ভার্চুয়াল ব্যালেন্স",
      toggleAutoTrade: "অটো টগল",
      resetPaper: "রিসেট",
      paperOrdersEmpty: "এখনো কোনো পেপার BUY বা SELL অর্ডার হয়নি।",
      chatTitle: "ওয়েব থেকে AI অ্যাসিস্ট্যান্ট চ্যাট",
      chatSub: "এখান থেকে পাঠানো প্রশ্ন সরাসরি আপনার ফোনের অনলাইন+লোকাল হাইব্রিড ব্রেইনে রান হবে এবং উত্তর এখানেও আসবে।",
      chatEmpty: "প্রথমে পেয়ারিং কোড দিয়ে ফোন সংযুক্ত করুন, তারপর যেকোনো প্রশ্ন পাঠান।",
      sendBtn: "পাঠান",
      footerNote: "Auto AI Lite • End-to-End Encrypted (AES-256-GCM) Web Bridge • Vercel Ready",
      disconnected: "সংযুক্ত নয়",
      connecting: "সংযুক্ত হচ্ছে...",
      waitingPhone: "ফোনের সাড়া পাওয়া যাচ্ছে না (অপেক্ষা করছে...)",
      connected: "ফোনের সাথে লাইভ সংযুক্ত",
      needCode: "অনুগ্রহ করে ফোনের পেয়ারিং কোড লিখুন (যেমন AUTO-XXXX-XXXX-XXXX)।"
    },
    en: {
      brandSubtitle: "Control your Android app live from the website",
      pairTitle: "Pair Android App (End-to-End Encrypted)",
      pairHint: "Copy the 'Web Pairing Code' from the Auto AI Lite Home screen on your phone and paste it here.",
      connectBtn: "Connect",
      disconnectBtn: "Disconnect",
      telemetryTitle: "Live Phone Telemetry",
      syncBtn: "Refresh",
      deviceLabel: "Device",
      orbLabel: "Floating Orb",
      aiLabel: "AI Engine",
      projLabel: "Screen Capture",
      langLabel: "App Language",
      ttsLabel: "Auto Speak",
      batteryLabel: "Battery",
      cpuLabel: "CPU Usage",
      chartTitle: "Real-Time Battery & CPU Graph",
      chartSubtitle: "Recharts Live Telemetry (Updates every 4s)",
      controlsTitle: "Remote Control Panel",
      zeroBillTag: "Zero Billing",
      startOrb: "Start Floating Orb",
      stopOrb: "Stop Orb",
      resumeAi: "Resume AI (ON)",
      pauseAi: "Pause AI (OFF)",
      toggleSpeak: "Toggle Auto-Speak",
      openApp: "Open App on Phone",
      scanLabel: "Trigger Remote Screen Scan (AI Vision)",
      scanBtn: "Scan Screen",
      speakLabel: "Speak Aloud on Phone Speaker (TTS)",
      speakBtn: "Speak",
      analysisTitle: "Latest Phone Screen / Chart Analysis",
      analysisEmpty: "Run 'Scan Screen' from here or the phone to inspect live candlestick momentum and AI insights.",
      paperBuyBtn: "Paper BUY ($100)",
      paperSellBtn: "Paper SELL ($100)",
      paperTitle: "Paper Auto Buy / Sell Trading",
      paperSubtitle: "Auto virtual orders ($100) triggered on screen scan signals",
      paperBalanceLabel: "Virtual Balance",
      toggleAutoTrade: "Toggle Auto",
      resetPaper: "Reset",
      paperOrdersEmpty: "No paper BUY or SELL orders executed yet.",
      chatTitle: "Remote AI Assistant Chat",
      chatSub: "Prompts sent here execute on your phone's Online+Local Hybrid Brain and stream back live.",
      chatEmpty: "Connect with your phone's pairing code first, then send any question.",
      sendBtn: "Send",
      footerNote: "Auto AI Lite • End-to-End Encrypted (AES-256-GCM) Web Bridge • Vercel Ready",
      disconnected: "Disconnected",
      connecting: "Connecting...",
      waitingPhone: "Connected to relay (waiting for phone)...",
      connected: "Live Connected to Phone",
      needCode: "Please enter a valid pairing code from your phone (e.g. AUTO-XXXX-XXXX-XXXX)."
    }
  };

  let uiLang = localStorage.getItem(LANG_STORAGE_KEY) || "bn";
  let pairingCode = "";
  let ws = null;
  let reconnectTimer = null;
  let lastPhoneSnapshot = null;
  const seenIds = new Set();

  const els = {
    headerOrb: document.getElementById("headerOrb"),
    connectionBadge: document.getElementById("connectionBadge"),
    connectionLabel: document.getElementById("connectionLabel"),
    pairingInput: document.getElementById("pairingInput"),
    pairForm: document.getElementById("pairForm"),
    connectBtn: document.getElementById("connectBtn"),
    disconnectBtn: document.getElementById("disconnectBtn"),
    noticeBanner: document.getElementById("noticeBanner"),
    syncBtn: document.getElementById("syncBtn"),
    statDevice: document.getElementById("statDevice"),
    statOrb: document.getElementById("statOrb"),
    statAi: document.getElementById("statAi"),
    statProjection: document.getElementById("statProjection"),
    statLang: document.getElementById("statLang"),
    statAutoSpeak: document.getElementById("statAutoSpeak"),
    statBattery: document.getElementById("statBattery"),
    statCpu: document.getElementById("statCpu"),
    chartBatteryPill: document.getElementById("chartBatteryPill"),
    chartCpuPill: document.getElementById("chartCpuPill"),
    chartTempPill: document.getElementById("chartTempPill"),
    btnStartOrb: document.getElementById("btnStartOrb"),
    btnStopOrb: document.getElementById("btnStopOrb"),
    btnResumeAi: document.getElementById("btnResumeAi"),
    btnPauseAi: document.getElementById("btnPauseAi"),
    btnLangBn: document.getElementById("btnLangBn"),
    btnLangEn: document.getElementById("btnLangEn"),
    btnToggleSpeak: document.getElementById("btnToggleSpeak"),
    btnOpenApp: document.getElementById("btnOpenApp"),
    scanPromptInput: document.getElementById("scanPromptInput"),
    btnScanScreen: document.getElementById("btnScanScreen"),
    speakInput: document.getElementById("speakInput"),
    btnSpeakText: document.getElementById("btnSpeakText"),
    analysisTrendChip: document.getElementById("analysisTrendChip"),
    analysisSignalChip: document.getElementById("analysisSignalChip"),
    analysisEmpty: document.getElementById("analysisEmpty"),
    analysisContent: document.getElementById("analysisContent"),
    analysisSubject: document.getElementById("analysisSubject"),
    buyerLabel: document.getElementById("buyerLabel"),
    sellerLabel: document.getElementById("sellerLabel"),
    buyerBar: document.getElementById("buyerBar"),
    btnPaperBuy: document.getElementById("btnPaperBuy"),
    btnPaperSell: document.getElementById("btnPaperSell"),
    analysisSummary: document.getElementById("analysisSummary"),
    analysisPoints: document.getElementById("analysisPoints"),
    analysisRisk: document.getElementById("analysisRisk"),
    paperAutoChip: document.getElementById("paperAutoChip"),
    paperBalance: document.getElementById("paperBalance"),
    btnToggleAutoTrade: document.getElementById("btnToggleAutoTrade"),
    btnResetPaper: document.getElementById("btnResetPaper"),
    paperOrdersList: document.getElementById("paperOrdersList"),
    chatLog: document.getElementById("chatLog"),
    chatForm: document.getElementById("chatForm"),
    chatInput: document.getElementById("chatInput")
  };

  function applyTranslations() {
    const dict = I18N[uiLang] || I18N.bn;
    document.documentElement.lang = uiLang;
    document.querySelectorAll("[data-i18n]").forEach((node) => {
      const key = node.getAttribute("data-i18n");
      if (dict[key]) node.textContent = dict[key];
    });
    document.querySelectorAll(".lang-btn").forEach((btn) => {
      btn.classList.toggle("active", btn.getAttribute("data-lang") === uiLang);
    });
  }

  function showNotice(msg) {
    if (!msg) {
      els.noticeBanner.classList.add("hidden");
      els.noticeBanner.textContent = "";
      return;
    }
    els.noticeBanner.textContent = msg;
    els.noticeBanner.classList.remove("hidden");
  }

  function setStatusBadge(mode, labelText) {
    els.connectionBadge.classList.remove("connected", "connecting");
    els.headerOrb.classList.remove("live");
    if (mode === "connected") {
      els.connectionBadge.classList.add("connected");
      els.headerOrb.classList.add("live");
    } else if (mode === "connecting") {
      els.connectionBadge.classList.add("connecting");
    }
    els.connectionLabel.textContent = labelText;
  }

  function normalizeCode(raw) {
    return (raw || "").trim().toUpperCase();
  }

  async function sha256Bytes(text) {
    const encoded = new TextEncoder().encode(text);
    const digest = await crypto.subtle.digest("SHA-256", encoded);
    return new Uint8Array(digest);
  }

  async function deriveTopic(code) {
    const bytes = await sha256Bytes(`auto-ai-lite-topic:${normalizeCode(code)}`);
    const hex = Array.from(bytes)
      .map((b) => b.toString(16).padStart(2, "0"))
      .join("");
    return `autoai_${hex.slice(0, 24)}`;
  }

  async function deriveAesKey(code) {
    const rawKey = await sha256Bytes(`auto-ai-lite-e2ee:${normalizeCode(code)}`);
    return crypto.subtle.importKey("raw", rawKey, { name: "AES-GCM" }, false, ["encrypt", "decrypt"]);
  }

  function bytesToBase64(bytes) {
    let binary = "";
    const chunk = 0x8000;
    for (let i = 0; i < bytes.length; i += chunk) {
      binary += String.fromCharCode(...bytes.subarray(i, i + chunk));
    }
    return btoa(binary);
  }

  function base64ToBytes(b64) {
    const binary = atob(b64.trim());
    const out = new Uint8Array(binary.length);
    for (let i = 0; i < binary.length; i++) {
      out[i] = binary.charCodeAt(i);
    }
    return out;
  }

  async function encryptPacket(code, obj) {
    const key = await deriveAesKey(code);
    const iv = crypto.getRandomValues(new Uint8Array(12));
    const plaintext = new TextEncoder().encode(JSON.stringify(obj));
    const encrypted = new Uint8Array(
      await crypto.subtle.encrypt({ name: "AES-GCM", iv, tagLength: 128 }, key, plaintext)
    );
    const combined = new Uint8Array(iv.length + encrypted.length);
    combined.set(iv, 0);
    combined.set(encrypted, iv.length);
    return bytesToBase64(combined);
  }

  async function decryptPacket(code, b64Payload) {
    try {
      const raw = base64ToBytes(b64Payload);
      if (raw.length <= 28) return null;
      const iv = raw.subarray(0, 12);
      const cipher = raw.subarray(12);
      const key = await deriveAesKey(code);
      const plainBuf = await crypto.subtle.decrypt(
        { name: "AES-GCM", iv, tagLength: 128 },
        key,
        cipher
      );
      return JSON.parse(new TextDecoder().decode(plainBuf));
    } catch {
      return null;
    }
  }

  async function sendCommand(type, payload = {}) {
    const dict = I18N[uiLang] || I18N.bn;
    if (!pairingCode) {
      showNotice(dict.needCode);
      return;
    }
    const packet = {
      v: 1,
      id: (crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random()}`),
      sender: "web",
      type,
      payload,
      ts: Date.now()
    };
    try {
      const topic = await deriveTopic(pairingCode);
      const encryptedBody = await encryptPacket(pairingCode, packet);
      const res = await fetch(`${RELAY_HTTP_BASE}/${topic}`, {
        method: "POST",
        headers: { "Content-Type": "text/plain; charset=utf-8" },
        body: encryptedBody
      });
      if (!res.ok) {
        throw new Error(`HTTP ${res.status}`);
      }
    } catch (err) {
      showNotice(`Command error (${type}): ${err.message}`);
    }
  }

  function disconnectRelay() {
    clearTimeout(reconnectTimer);
    if (ws) {
      ws.onclose = null;
      ws.close();
      ws = null;
    }
    pairingCode = "";
    lastPhoneSnapshot = null;
    localStorage.removeItem(STORAGE_KEY);
    els.disconnectBtn.classList.add("hidden");
    els.statBattery.textContent = "—";
    els.statCpu.textContent = "—";
    els.chartBatteryPill.textContent = "BAT —";
    els.chartCpuPill.textContent = "CPU —";
    els.chartTempPill.classList.add("hidden");
    window.dispatchEvent(new CustomEvent("autoai:telemetry-reset"));
    const dict = I18N[uiLang] || I18N.bn;
    setStatusBadge("disconnected", dict.disconnected);
  }

  async function connectRelay(rawCode) {
    const dict = I18N[uiLang] || I18N.bn;
    const code = normalizeCode(rawCode);
    if (code.length < 8) {
      showNotice(dict.needCode);
      return;
    }
    clearTimeout(reconnectTimer);
    if (ws) {
      ws.onclose = null;
      ws.close();
      ws = null;
    }

    pairingCode = code;
    els.pairingInput.value = code;
    localStorage.setItem(STORAGE_KEY, code);
    els.disconnectBtn.classList.remove("hidden");
    showNotice("");
    setStatusBadge("connecting", dict.connecting);

    const topic = await deriveTopic(code);
    ws = new WebSocket(`${RELAY_WS_BASE}/${topic}/ws?since=20s`);

    ws.onopen = () => {
      setStatusBadge("connecting", dict.waitingPhone);
      sendCommand("PING");
    };

    ws.onmessage = async (event) => {
      const lines = String(event.data || "").split("\n");
      for (const line of lines) {
        const trimmed = line.trim();
        if (!trimmed) continue;
        try {
          const frame = JSON.parse(trimmed);
          if (frame.event !== "message" || !frame.message) continue;
          const packet = await decryptPacket(pairingCode, frame.message);
          if (!packet || packet.sender !== "android") continue;
          if (packet.id && seenIds.has(packet.id)) continue;
          if (packet.id) seenIds.add(packet.id);
          if (packet.type === "STATUS_SNAPSHOT" && packet.payload) {
            renderPhoneSnapshot(packet.payload);
          }
        } catch {
          // ignore malformed frames
        }
      }
    };

    ws.onclose = () => {
      if (!pairingCode) return;
      setStatusBadge("connecting", dict.connecting);
      reconnectTimer = setTimeout(() => {
        if (pairingCode) connectRelay(pairingCode);
      }, 3000);
    };
  }

  function renderPhoneSnapshot(data) {
    lastPhoneSnapshot = data;
    const dict = I18N[uiLang] || I18N.bn;
    setStatusBadge("connected", dict.connected);

    els.statDevice.textContent = data.deviceModel || "Android";
    els.statOrb.textContent = data.isOverlayRunning ? "ON" : "OFF";
    els.statOrb.style.color = data.isOverlayRunning ? "var(--emerald)" : "var(--text-secondary)";

    els.statAi.textContent = data.isAiActive ? "ACTIVE" : "PAUSED";
    els.statAi.style.color = data.isAiActive ? "var(--cyan)" : "var(--amber)";

    els.statProjection.textContent = data.hasScreenProjection ? "READY" : "NEEDS START";
    els.statProjection.style.color = data.hasScreenProjection ? "var(--emerald)" : "var(--amber)";

    els.statLang.textContent = (data.language || "bn").toUpperCase();
    els.statAutoSpeak.textContent = data.autoSpeakReplies ? "ON" : "OFF";

    if (data.telemetry) {
      const bat = Number(data.telemetry.batteryPercent ?? 0);
      const cpu = Number(data.telemetry.cpuPercent ?? 0);
      const temp = Number(data.telemetry.batteryTempC ?? 0);
      const charging = Boolean(data.telemetry.isCharging);
      els.statBattery.textContent = `${bat}%${charging ? " ⚡" : ""}`;
      els.statCpu.textContent = `${cpu.toFixed(1)}%`;
      els.chartBatteryPill.textContent = `BAT ${bat}%${charging ? " ⚡" : ""}`;
      els.chartCpuPill.textContent = `CPU ${cpu.toFixed(1)}%`;
      if (temp > 0) {
        els.chartTempPill.textContent = `${temp.toFixed(1)}°C`;
        els.chartTempPill.classList.remove("hidden");
      } else {
        els.chartTempPill.classList.add("hidden");
      }
      window.dispatchEvent(new CustomEvent("autoai:telemetry", { detail: data.telemetry }));
    }

    if (data.notice) {
      showNotice(data.notice);
    }

    renderAnalysis(data.analysis);
    renderPaperTrading(data.paperTrading);
    renderMessages(data.messages || []);
  }

  function renderAnalysis(analysis) {
    if (!analysis || analysis.status === "IDLE") {
      els.analysisTrendChip.textContent = "IDLE";
      els.analysisTrendChip.className = "chip";
      els.analysisEmpty.classList.remove("hidden");
      els.analysisContent.classList.add("hidden");
      return;
    }

    if (analysis.status === "SCANNING") {
      els.analysisTrendChip.textContent = `${analysis.progressPercent || 0}%`;
      els.analysisTrendChip.className = "chip chip-cyan";
      els.analysisEmpty.classList.remove("hidden");
      els.analysisEmpty.textContent = analysis.stageLabel || "Scanning...";
      els.analysisContent.classList.add("hidden");
      return;
    }

    if (analysis.status === "ERROR") {
      els.analysisTrendChip.textContent = "ERROR";
      els.analysisTrendChip.className = "chip chip-bear";
      els.analysisEmpty.classList.remove("hidden");
      els.analysisEmpty.textContent = analysis.message || "Analysis error";
      els.analysisContent.classList.add("hidden");
      return;
    }

    els.analysisEmpty.classList.add("hidden");
    els.analysisContent.classList.remove("hidden");

    const trend = (analysis.trendDirection || "NEUTRAL").toUpperCase();
    els.analysisTrendChip.textContent = trend;
    els.analysisTrendChip.className =
      trend === "BULLISH" ? "chip chip-bull" : trend === "BEARISH" ? "chip chip-bear" : "chip chip-cyan";

    const signal = (analysis.tradeSignal || "WAIT").toUpperCase();
    const confidence = Number(analysis.signalConfidencePercent ?? 50);
    els.analysisSignalChip.textContent = `${signal} • ${confidence}%`;
    els.analysisSignalChip.className =
      signal === "BUY" ? "chip chip-bull" : signal === "SELL" ? "chip chip-bear" : "chip chip-cyan";

    const buyer = Number(analysis.buyerStrengthPercent ?? 50);
    const seller = Number(analysis.sellerStrengthPercent ?? 100 - buyer);

    els.analysisSubject.textContent = analysis.subjectName || "Screen Analysis";
    els.buyerLabel.textContent = `Buyers ${buyer}%`;
    els.sellerLabel.textContent = `Sellers ${seller}%`;
    els.buyerBar.style.width = `${Math.max(0, Math.min(100, buyer))}%`;
    els.analysisSummary.textContent = analysis.spokenSummary || "";

    els.analysisPoints.innerHTML = "";
    (analysis.keyPoints || []).forEach((pt) => {
      const li = document.createElement("li");
      li.textContent = pt;
      els.analysisPoints.appendChild(li);
    });
    els.analysisRisk.textContent = analysis.riskNote || "";
  }

  function renderPaperTrading(paper) {
    if (!paper) return;
    const dict = I18N[uiLang] || I18N.bn;
    const autoOn = Boolean(paper.autoExecute);
    els.paperAutoChip.textContent = autoOn ? "AUTO ON" : "AUTO OFF";
    els.paperAutoChip.className = autoOn ? "chip chip-bull" : "chip";

    const balance = Number(paper.balanceUsd ?? 10000);
    els.paperBalance.textContent = `$${balance.toLocaleString("en-US", {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2
    })}`;

    const orders = Array.isArray(paper.orders) ? paper.orders : [];
    els.paperOrdersList.innerHTML = "";
    if (!orders.length) {
      const empty = document.createElement("div");
      empty.className = "empty-box small";
      empty.textContent = dict.paperOrdersEmpty;
      els.paperOrdersList.appendChild(empty);
      return;
    }

    orders.forEach((order) => {
      const row = document.createElement("div");
      row.className = "order-row";

      const left = document.createElement("div");
      left.className = "order-left";

      const badge = document.createElement("span");
      const isBuy = (order.side || "").toUpperCase() === "BUY";
      badge.className = `chip ${isBuy ? "chip-bull" : "chip-bear"}`;
      badge.textContent = order.side || "BUY";

      const meta = document.createElement("div");
      meta.className = "order-meta";

      const pair = document.createElement("span");
      pair.className = "order-pair";
      pair.textContent = order.pair || "MARKET";

      const sub = document.createElement("span");
      sub.className = "order-sub";
      const timeStr = order.ts ? new Date(order.ts).toLocaleTimeString() : "";
      sub.textContent = `${order.source || "AUTO"} • ${order.confidencePercent || 0}%${timeStr ? ` • ${timeStr}` : ""}`;

      meta.appendChild(pair);
      meta.appendChild(sub);
      left.appendChild(badge);
      left.appendChild(meta);

      const amt = document.createElement("span");
      amt.className = "order-amt";
      amt.textContent = `$${Number(order.amountUsd || 100).toFixed(0)}`;

      row.appendChild(left);
      row.appendChild(amt);
      els.paperOrdersList.appendChild(row);
    });
  }

  function renderMessages(msgs) {
    const dict = I18N[uiLang] || I18N.bn;
    els.chatLog.innerHTML = "";
    if (!msgs.length) {
      const empty = document.createElement("div");
      empty.className = "chat-empty";
      empty.textContent = dict.chatEmpty;
      els.chatLog.appendChild(empty);
      return;
    }

    msgs.forEach((m) => {
      const bubble = document.createElement("div");
      bubble.className = `msg ${m.isUser ? "user" : "ai"}`;
      bubble.textContent = m.text || "";
      els.chatLog.appendChild(bubble);
    });
    els.chatLog.scrollTop = els.chatLog.scrollHeight;
  }

  // Event bindings
  document.querySelectorAll(".lang-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      uiLang = btn.getAttribute("data-lang") || "bn";
      localStorage.setItem(LANG_STORAGE_KEY, uiLang);
      applyTranslations();
      window.dispatchEvent(new CustomEvent("autoai:lang-change", { detail: uiLang }));
      if (lastPhoneSnapshot) {
        setStatusBadge("connected", I18N[uiLang].connected);
      }
    });
  });

  els.pairForm.addEventListener("submit", (e) => {
    e.preventDefault();
    connectRelay(els.pairingInput.value);
  });

  els.disconnectBtn.addEventListener("click", disconnectRelay);
  els.syncBtn.addEventListener("click", () => sendCommand("PING"));
  els.btnStartOrb.addEventListener("click", () => sendCommand("START_OVERLAY"));
  els.btnStopOrb.addEventListener("click", () => sendCommand("STOP_OVERLAY"));
  els.btnResumeAi.addEventListener("click", () => sendCommand("SET_AI_ACTIVE", { active: true }));
  els.btnPauseAi.addEventListener("click", () => sendCommand("SET_AI_ACTIVE", { active: false }));
  els.btnLangBn.addEventListener("click", () => sendCommand("SET_LANGUAGE", { language: "bn" }));
  els.btnLangEn.addEventListener("click", () => sendCommand("SET_LANGUAGE", { language: "en" }));
  els.btnToggleSpeak.addEventListener("click", () => {
    const next = lastPhoneSnapshot ? !lastPhoneSnapshot.autoSpeakReplies : true;
    sendCommand("SET_AUTO_SPEAK", { enabled: next });
  });
  els.btnOpenApp.addEventListener("click", () => sendCommand("OPEN_APP"));

  els.btnScanScreen.addEventListener("click", () => {
    const prompt = els.scanPromptInput.value.trim();
    sendCommand("SCAN_SCREEN", { prompt });
  });

  function sendManualPaperOrder(side) {
    const analysis = lastPhoneSnapshot && lastPhoneSnapshot.analysis;
    const pair = (analysis && analysis.subjectName) || "USD/BRL";
    const confidencePercent = (analysis && analysis.signalConfidencePercent) || 68;
    sendCommand("EXECUTE_PAPER_TRADE", { side, pair, confidencePercent });
  }

  els.btnPaperBuy.addEventListener("click", () => sendManualPaperOrder("BUY"));
  els.btnPaperSell.addEventListener("click", () => sendManualPaperOrder("SELL"));

  els.btnToggleAutoTrade.addEventListener("click", () => {
    const current = lastPhoneSnapshot && lastPhoneSnapshot.paperTrading
      ? Boolean(lastPhoneSnapshot.paperTrading.autoExecute)
      : true;
    sendCommand("SET_AUTO_TRADE", { enabled: !current });
  });

  els.btnResetPaper.addEventListener("click", () => sendCommand("RESET_PAPER_ACCOUNT"));

  els.btnSpeakText.addEventListener("click", () => {
    const text = els.speakInput.value.trim();
    if (!text) return;
    sendCommand("SPEAK_TEXT", { text });
    els.speakInput.value = "";
  });

  els.chatForm.addEventListener("submit", (e) => {
    e.preventDefault();
    const prompt = els.chatInput.value.trim();
    if (!prompt) return;
    sendCommand("ASK_AI", { prompt });
    els.chatInput.value = "";
  });

  document.querySelectorAll(".prompt-chip").forEach((chip) => {
    chip.addEventListener("click", () => {
      const prompt = chip.getAttribute("data-prompt");
      if (prompt) sendCommand("ASK_AI", { prompt });
    });
  });

  // Boot
  applyTranslations();
  const urlCode = new URLSearchParams(window.location.search).get("code");
  const savedCode = urlCode || localStorage.getItem(STORAGE_KEY) || "";
  if (savedCode) {
    connectRelay(savedCode);
  }
})();
