import React from "https://esm.sh/react@18.3.1";
import { createRoot } from "https://esm.sh/react-dom@18.3.1/client";
import {
  Area,
  AreaChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from "https://esm.sh/recharts@2.15.0?deps=react@18.3.1,react-dom@18.3.1";

const h = React.createElement;
const MAX_POINTS = 30;

let chartPoints = [];
let currentLang = localStorage.getItem("auto_ai_lite_web_lang") || "bn";

const mountEl = document.getElementById("telemetryChartRoot");
const root = mountEl ? createRoot(mountEl) : null;

function CustomTooltip({ active, payload, label }) {
  if (!active || !payload || !payload.length) return null;
  const row = payload[0]?.payload;
  const isBn = currentLang === "bn";
  return h(
    "div",
    { className: "recharts-custom-tooltip" },
    h("div", { className: "tt-time" }, label),
    h(
      "div",
      { className: "tt-row tt-battery" },
      `${isBn ? "ব্যাটারি" : "Battery"}: ${row.battery}% (${
        row.charging ? (isBn ? "চার্জ হচ্ছে" : "Charging") : (isBn ? "ব্যাটারি মোড" : "Discharging")
      })`
    ),
    row.temp > 0
      ? h("div", { className: "tt-row tt-temp" }, `${isBn ? "তাপমাত্রা" : "Temp"}: ${row.temp}°C`)
      : null,
    h("div", { className: "tt-row tt-cpu" }, `${isBn ? "সিপিইউ" : "CPU"}: ${row.cpu}%`)
  );
}

function TelemetryChart({ data, lang }) {
  const isBn = lang === "bn";
  if (!data || data.length === 0) {
    return h(
      "div",
      { className: "empty-box chart-empty" },
      isBn
        ? "ফোন সংযুক্ত হলে প্রতি ৪ সেকেন্ডে আসল ব্যাটারি ও সিপিইউ গ্রাফ এখানে লাইভ আপডেট হবে।"
        : "Connect your phone to stream live Battery & CPU telemetry every 4 seconds into this Recharts graph."
    );
  }

  return h(
    "div",
    { className: "recharts-wrapper-box" },
    h(
      ResponsiveContainer,
      { width: "100%", height: 240 },
      h(
        AreaChart,
        {
          data,
          margin: { top: 10, right: 12, left: -16, bottom: 0 }
        },
        h(
          "defs",
          null,
          h(
            "linearGradient",
            { id: "batteryGrad", x1: "0", y1: "0", x2: "0", y2: "1" },
            h("stop", { offset: "5%", stopColor: "#00E676", stopOpacity: 0.45 }),
            h("stop", { offset: "95%", stopColor: "#00E676", stopOpacity: 0.02 })
          ),
          h(
            "linearGradient",
            { id: "cpuGrad", x1: "0", y1: "0", x2: "0", y2: "1" },
            h("stop", { offset: "5%", stopColor: "#00E5FF", stopOpacity: 0.42 }),
            h("stop", { offset: "95%", stopColor: "#00E5FF", stopOpacity: 0.02 })
          )
        ),
        h(CartesianGrid, {
          strokeDasharray: "3 3",
          stroke: "rgba(142, 169, 179, 0.16)"
        }),
        h(XAxis, {
          dataKey: "time",
          stroke: "#8EA9B3",
          tick: { fontSize: 11, fill: "#8EA9B3" },
          minTickGap: 18
        }),
        h(YAxis, {
          domain: [0, 100],
          unit: "%",
          stroke: "#8EA9B3",
          tick: { fontSize: 11, fill: "#8EA9B3" }
        }),
        h(Tooltip, { content: h(CustomTooltip) }),
        h(Legend, {
          wrapperStyle: { fontSize: "12px", paddingTop: "6px" }
        }),
        h(Area, {
          type: "monotone",
          dataKey: "battery",
          name: isBn ? "ব্যাটারি (%)" : "Battery (%)",
          stroke: "#00E676",
          strokeWidth: 2.2,
          fillOpacity: 1,
          fill: "url(#batteryGrad)",
          isAnimationActive: false
        }),
        h(Area, {
          type: "monotone",
          dataKey: "cpu",
          name: isBn ? "সিপিইউ (%)" : "CPU (%)",
          stroke: "#00E5FF",
          strokeWidth: 2.2,
          fillOpacity: 1,
          fill: "url(#cpuGrad)",
          isAnimationActive: false
        })
      )
    )
  );
}

function render() {
  if (!root) return;
  root.render(h(TelemetryChart, { data: chartPoints, lang: currentLang }));
}

function pushPoint(detail) {
  if (!detail) return;
  const ts = Number(detail.sampledAt || Date.now());
  const timeStr = new Date(ts).toLocaleTimeString([], {
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit"
  });
  const point = {
    time: timeStr,
    battery: Number(detail.batteryPercent ?? 0),
    cpu: Number(detail.cpuPercent ?? 0),
    temp: Number(detail.batteryTempC ?? 0),
    charging: Boolean(detail.isCharging)
  };
  chartPoints = [...chartPoints.slice(-(MAX_POINTS - 1)), point];
  render();
}

window.addEventListener("autoai:telemetry", (e) => {
  pushPoint(e.detail);
});

window.addEventListener("autoai:telemetry-reset", () => {
  chartPoints = [];
  render();
});

window.addEventListener("autoai:lang-change", (e) => {
  currentLang = e.detail || "bn";
  render();
});

render();
