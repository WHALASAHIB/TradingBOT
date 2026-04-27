import React, { useState } from "react";

export default function TradingControls({ maxPositionValue, onTrade }) {
  const [quantity, setQuantity] = useState(10);
  return (
    <div className="tv-panel p-4">
      <h2 className="font-semibold mb-2">Manual Trading</h2>
      <div className="text-xs text-slate-400 mb-2">Max Position Value: <span className="text-slate-200 font-semibold">${Number(maxPositionValue || 0).toLocaleString()}</span></div>
      <input
        type="number"
        min="1"
        value={quantity}
        onChange={(e) => setQuantity(Number(e.target.value))}
        className="w-full bg-slate-800/80 border border-slate-600 rounded-xl p-2 mb-3 focus:outline-none focus:ring-2 focus:ring-indigo-500"
      />
      <div className="flex gap-2">
        <button onClick={() => onTrade("buy", quantity)} className="flex-1 bg-emerald-600 hover:bg-emerald-500 rounded-xl py-2 font-semibold transition">BUY</button>
        <button onClick={() => onTrade("sell", quantity)} className="flex-1 bg-rose-600 hover:bg-rose-500 rounded-xl py-2 font-semibold transition">SELL</button>
      </div>
    </div>
  );
}
