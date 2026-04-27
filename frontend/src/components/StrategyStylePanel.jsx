import React from "react";
import toast from "react-hot-toast";
import { Link } from "react-router-dom";
import { useTrading } from "../context/TradingContext";

const cards = [
  {
    id: "SAFE",
    title: "Safe",
    body: "Tighter RSI gates (25/75), smaller auto size, conservative risk caps. Fewer trades, smaller swings."
  },
  {
    id: "PASSIVE",
    title: "Passive",
    body: "Baseline demo: RSI 30/70, moderate sizing. Balanced signal frequency vs noise."
  },
  {
    id: "AGGRESSIVE",
    title: "Aggressive",
    body: "Looser RSI gates (40/60), larger auto size, wider risk budget. More activity (still simulated)."
  }
];

export default function StrategyStylePanel() {
  const { tradingStyle, setTradingStyle } = useTrading();

  const active = (tradingStyle && tradingStyle.style) || "PASSIVE";
  const customLabel =
    active === "CUSTOM" && tradingStyle?.customStrategyTitle
      ? `${tradingStyle.customStrategyTitle} (CUSTOM)`
      : active === "CUSTOM"
        ? "CUSTOM"
        : active;

  return (
    <div className="tv-panel p-4 space-y-3">
      <div>
        <div className="text-sm font-bold">Bot strategy (simulated)</div>
        <p className="text-xs text-slate-400 mt-1">
          {tradingStyle?.strategy ||
            "SMA50 / SMA200 crossover with RSI confirmation — same engine for all modes; presets change RSI thresholds, auto-trade size, and risk limits."}
        </p>
        <div className="mt-2 text-[11px] text-slate-500 space-y-1">
          <div>
            <span className="text-slate-400">Active mode:</span>{" "}
            <span className="text-indigo-200 font-extrabold">{customLabel}</span>
            <span className="text-slate-500 mx-2">·</span>
            <span className="text-slate-400">RSI oversold / overbought:</span>{" "}
            <span className="text-slate-200">
              {tradingStyle?.rsiOversold ?? "—"} / {tradingStyle?.rsiOverbought ?? "—"}
            </span>
            <span className="text-slate-500 mx-2">·</span>
            <span className="text-slate-400">Auto qty:</span>{" "}
            <span className="text-slate-200">{tradingStyle?.defaultAutoQty ?? "—"}</span>
          </div>
        </div>
      </div>
      <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-2">
        {cards.map((c) => (
          <button
            key={c.id}
            type="button"
            onClick={async () => {
              try {
                await setTradingStyle(c.id);
                toast.success(`Mode: ${c.title}`);
              } catch (e) {
                toast.error("Could not update trading style");
              }
            }}
            className={`text-left rounded-xl border px-3 py-2 transition ${
              active === c.id
                ? "border-indigo-500/70 bg-indigo-500/10"
                : "border-slate-800 bg-slate-950/40 hover:border-slate-600"
            }`}
          >
            <div className="text-xs font-extrabold text-slate-100">{c.title}</div>
            <div className="text-[10px] text-slate-500 mt-1 leading-snug">{c.body}</div>
          </button>
        ))}
        <Link
          to="/strategies"
          className={`text-left rounded-xl border px-3 py-2 transition block ${
            active === "CUSTOM" ? "border-indigo-500/70 bg-indigo-500/10" : "border-slate-800 bg-slate-950/40 hover:border-slate-600"
          }`}
        >
          <div className="text-xs font-extrabold text-slate-100">Custom marketplace</div>
          <div className="text-[10px] text-slate-500 mt-1 leading-snug">
            Search, filter by price, inspect performance curves, then apply a catalog strategy to the bot.
          </div>
        </Link>
      </div>
    </div>
  );
}
