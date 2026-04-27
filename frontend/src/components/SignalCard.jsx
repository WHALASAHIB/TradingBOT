import React from "react";

export default function SignalCard({ signal }) {
  const action = signal.action || "HOLD";
  const color = action === "BUY" ? "text-emerald-400" : action === "SELL" ? "text-rose-400" : "text-amber-300";
  const bar = action === "BUY" ? "bg-emerald-500" : action === "SELL" ? "bg-rose-500" : "bg-amber-400";

  return (
    <div className="tv-panel p-4">
      <h2 className="font-semibold mb-2">Trading Signal</h2>
      <div className={`text-3xl font-extrabold ${color}`}>{action}</div>
      <div className="w-full bg-slate-700 rounded-full h-2 mt-3 overflow-hidden">
        <div className={`${bar} h-2 rounded-full transition-all duration-500`} style={{ width: `${signal.confidence || 0}%` }} />
      </div>
      <div className="text-xs mt-2 text-slate-300">Confidence: {signal.confidence || 0}%</div>
      <div className="mt-3 grid grid-cols-3 gap-2 text-xs">
        <div className="bg-slate-800/60 p-2 rounded-lg">SMA50<br /><b>{signal.sma20 ?? "--"}</b></div>
        <div className="bg-slate-800/60 p-2 rounded-lg">SMA200<br /><b>{signal.sma50 ?? "--"}</b></div>
        <div className="bg-slate-800/60 p-2 rounded-lg">RSI14<br /><b>{signal.rsi ?? "--"}</b></div>
      </div>
    </div>
  );
}
