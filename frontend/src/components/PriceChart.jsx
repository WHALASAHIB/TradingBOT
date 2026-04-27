import React, { useMemo } from "react";
import {
  LineChart,
  Line,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  ResponsiveContainer,
  Brush,
  Legend,
  ReferenceLine
} from "recharts";
import { useChartTools } from "../context/ChartToolsContext";

export default function PriceChart({ ohlc, heightPct = 88, className = "tv-panel p-4 h-[28rem]" }) {
  const {
    tool,
    trendLines,
    fibZones,
    chartLabels,
    registerChartClick,
    settingsOpen,
    setSettingsOpen,
    showSma50,
    setShowSma50,
    showSma200,
    setShowSma200
  } = useChartTools();

  const series = Array.isArray(ohlc) ? ohlc : [];
  const base = useMemo(
    () =>
      series.map((x, i, arr) => {
        const sma = (n) => (i + 1 < n ? null : Number((arr.slice(i - n + 1, i + 1).reduce((s, c) => s + Number(c.close || 0), 0) / n).toFixed(2)));
        const t = typeof x.time === "string" ? x.time : "";
        return { time: t.length >= 10 ? t.slice(5, 10) : t || "—", close: Number(x.close) || 0, sma50: sma(50), sma200: sma(200), _i: i };
      }),
    [series]
  );

  const data = useMemo(() => {
    const rows = base.map((r) => ({ ...r }));
    trendLines.forEach((seg, ti) => {
      const ia = rows.findIndex((d) => d.time === seg.a.timeKey);
      const ib = rows.findIndex((d) => d.time === seg.b.timeKey);
      if (ia < 0 || ib < 0) {
        return;
      }
      const ya = seg.a.close;
      const yb = seg.b.close;
      const lo = Math.min(ia, ib);
      const hi = Math.max(ia, ib);
      rows.forEach((row, i) => {
        const key = `trend${ti}`;
        if (i < lo || i > hi) {
          row[key] = null;
        } else if (ia === ib) {
          row[key] = i === ia ? ya : null;
        } else {
          const t = (i - ia) / (ib - ia);
          row[key] = ya + t * (yb - ya);
        }
      });
    });
    return rows;
  }, [base, trendLines]);

  const lastFib = fibZones.length ? fibZones[fibZones.length - 1] : null;

  const onChartClick = (e) => {
    if (tool === "cross") {
      return;
    }
    const pl = e?.activePayload?.[0]?.payload;
    if (!pl) {
      return;
    }
    registerChartClick(pl.time, pl.close, pl._i);
  };

  return (
    <div className={className + " relative"}>
      <h2 className="font-semibold mb-2">Price & Indicators</h2>
      <p className="text-xs text-slate-400 mb-2">
        {tool === "cross" && "Crosshair: default chart inspect."}
        {tool === "trend" && "Trend: click two candles to draw a segment."}
        {tool === "fib" && "Fib: click low then high (by price) on two candles."}
        {tool === "text" && "Text: click a candle to attach a label."}
        {tool === "settings" && "Settings: toggle SMA overlays."}
      </p>
      <ResponsiveContainer width="100%" height={`${heightPct}%`}>
        <LineChart data={data} onClick={onChartClick}>
          <CartesianGrid stroke="#334155" strokeDasharray="3 3" />
          <XAxis dataKey="time" stroke="#94a3b8" />
          <YAxis stroke="#94a3b8" domain={["auto", "auto"]} />
          <Tooltip contentStyle={{ background: "#0f172a", border: "1px solid #334155", borderRadius: 12 }} />
          <Legend />
          <Line type="monotone" dataKey="close" stroke="#38bdf8" strokeWidth={2} dot={false} name="Price" isAnimationActive={false} />
          {showSma50 && (
            <Line type="monotone" dataKey="sma50" stroke="#22c55e" strokeWidth={2} dot={false} name="SMA50" isAnimationActive={false} />
          )}
          {showSma200 && (
            <Line type="monotone" dataKey="sma200" stroke="#f472b6" strokeWidth={2} dot={false} name="SMA200" isAnimationActive={false} />
          )}
          {trendLines.map((_, ti) => (
            <Line
              key={`tl-${ti}`}
              type="linear"
              dataKey={`trend${ti}`}
              stroke="#fde047"
              strokeWidth={2}
              dot={false}
              name={ti === 0 ? "Trend" : `Trend ${ti + 1}`}
              connectNulls
              isAnimationActive={false}
            />
          ))}
          {lastFib &&
            lastFib.levels.map((l) => (
              <ReferenceLine
                key={l.label}
                y={l.y}
                stroke="#fbbf24"
                strokeDasharray="5 5"
                label={{ value: l.label, fill: "#fbbf24", fontSize: 10 }}
              />
            ))}
          <Brush dataKey="time" height={24} stroke="#818cf8" travellerWidth={8} />
        </LineChart>
      </ResponsiveContainer>
      {chartLabels.length > 0 && (
        <div className="mt-1 text-[10px] text-amber-200/90 flex flex-wrap gap-2">
          {chartLabels.map((lab, i) => (
            <span key={`${lab.timeKey}-${i}`} className="bg-black/40 px-2 py-0.5 rounded border border-amber-900/40">
              {lab.timeKey}: {lab.label}
            </span>
          ))}
        </div>
      )}
      {settingsOpen && (
        <div className="absolute right-2 top-12 z-20 tv-panel p-3 text-xs w-48 space-y-2 border border-slate-700">
          <div className="font-bold text-slate-200">Chart settings</div>
          <label className="flex items-center gap-2 cursor-pointer">
            <input type="checkbox" checked={showSma50} onChange={(e) => setShowSma50(e.target.checked)} />
            SMA 50
          </label>
          <label className="flex items-center gap-2 cursor-pointer">
            <input type="checkbox" checked={showSma200} onChange={(e) => setShowSma200(e.target.checked)} />
            SMA 200
          </label>
          <button type="button" className="w-full mt-1 py-1 rounded-lg bg-slate-800 hover:bg-slate-700" onClick={() => setSettingsOpen(false)}>
            Close
          </button>
        </div>
      )}
    </div>
  );
}
