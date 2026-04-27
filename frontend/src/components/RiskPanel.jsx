import React from "react";

export default function RiskPanel({ risk, onUpdate }) {
  const p = risk.params || {};
  const warn = (risk.dailyLoss || 0) > (risk.dailyLossLimit || Infinity);

  const slider = (label, key, max) => (
    <div className="mb-3">
      <label className="text-xs text-slate-300">{label}: <span className="font-semibold text-slate-100">{Math.round((p[key] || 0) * 100)}%</span></label>
      <input
        type="range"
        min="0"
        max={max}
        step="0.01"
        value={p[key] || 0}
        onChange={(e) => onUpdate({ ...p, [key]: Number(e.target.value) })}
        className="w-full accent-indigo-500"
      />
    </div>
  );

  return (
    <div className="tv-panel p-4">
      <h2 className="font-semibold mb-2">Risk Management</h2>
      <div className="grid md:grid-cols-3 gap-4">
        <div className="md:col-span-2">
          {slider("Position Size Limit", "maxPositionPercent", 0.25)}
          {slider("Stop Loss", "stopLossPercent", 0.15)}
          {slider("Take Profit", "takeProfitPercent", 0.25)}
        </div>
        <div className="bg-slate-800/60 rounded-xl p-3 text-sm space-y-1">
          <div>Daily Loss: <b>${risk.dailyLoss ?? 0}</b></div>
          <div>Limit: <b>${risk.dailyLossLimit ?? 0}</b></div>
          <div>Portfolio: <b>${risk.portfolioValue ?? 0}</b></div>
          {warn && <div className="mt-2 text-rose-400 font-semibold">Warning: Loss limit exceeded</div>}
        </div>
      </div>
    </div>
  );
}
