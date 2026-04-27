import React from "react";
import { LineChart, Line, ResponsiveContainer, Tooltip } from "recharts";

export default function BacktestPanel({ results, onRun }) {
  const curve = (results.equityCurve || []).map((v, i) => ({ i, v }));
  const positive = Number(results.totalPnL || 0) >= 0;

  return (
    <div className="tv-panel p-4">
      <div className="flex items-center justify-between mb-2">
        <h2 className="font-semibold">Backtesting</h2>
        <button onClick={onRun} className="bg-indigo-600 hover:bg-indigo-500 px-3 py-1 rounded-xl transition">Run Backtest</button>
      </div>
      <div className="grid grid-cols-2 gap-2 text-sm">
        <div className="bg-slate-800/70 p-2 rounded-lg">Sharpe: <b>{results.sharpeRatio ?? 0}</b></div>
        <div className="bg-slate-800/70 p-2 rounded-lg">Max DD: <b>{results.maxDrawdown ?? 0}%</b></div>
        <div className="bg-slate-800/70 p-2 rounded-lg">Win Rate: <b>{results.winRate ?? 0}%</b></div>
        <div className={`p-2 rounded-lg ${positive ? "bg-emerald-900/40" : "bg-rose-900/40"}`}>Total P&L: <b>{results.totalPnL ?? 0}</b></div>
      </div>
      <div className="h-28 mt-3">
        <ResponsiveContainer width="100%" height="100%">
          <LineChart data={curve}>
            <Tooltip contentStyle={{ background: "#0f172a", border: "1px solid #334155", borderRadius: 12 }} />
            <Line dataKey="v" stroke="#22c55e" strokeWidth={2} dot={false} />
          </LineChart>
        </ResponsiveContainer>
      </div>
    </div>
  );
}
