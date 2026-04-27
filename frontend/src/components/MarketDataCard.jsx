import React from "react";
import { useTrading } from "../context/TradingContext";

export default function MarketDataCard({ market }) {
  const { symbol } = useTrading();
  const positive = (market.changePercent || 0) >= 0;
  return (
    <div className="tv-panel p-4">
      <div className="flex items-start justify-between mb-2">
        <h2 className="font-semibold">Market Data</h2>
        <span className="text-xs px-2 py-1 rounded bg-slate-800 text-slate-300">{symbol}</span>
      </div>
      <div className="text-4xl font-extrabold tracking-tight">${market.price || "--"}</div>
      <div className="mt-2 grid grid-cols-2 gap-2 text-sm">
        <div className="bg-slate-800/60 rounded-lg p-2">Bid<br /><span className="font-semibold">{market.bid ?? "--"}</span></div>
        <div className="bg-slate-800/60 rounded-lg p-2">Ask<br /><span className="font-semibold">{market.ask ?? "--"}</span></div>
      </div>
      <div className={`mt-3 text-sm font-semibold ${positive ? "text-emerald-400" : "text-rose-400"}`}>
        {positive ? "▲" : "▼"} {market.changePercent ?? 0}% 24h Change
      </div>
    </div>
  );
}
