import React from "react";
import { useTrading } from "../../context/TradingContext";

const rows = [
  { s: "AAPL", n: "Apple Inc." },
  { s: "MSFT", n: "Microsoft" },
  { s: "NVDA", n: "NVIDIA" },
  { s: "TSLA", n: "Tesla" },
  { s: "AMZN", n: "Amazon" }
];

export default function TvWatchlist() {
  const { symbol, setSymbol } = useTrading();

  return (
    <div className="rounded-2xl border border-slate-800 bg-[#0b0e11] overflow-hidden">
      <div className="px-3 py-2 border-b border-slate-800 flex items-center justify-between">
        <div className="text-xs font-bold text-slate-200">Watchlist</div>
        <div className="text-[11px] text-slate-500">Simulated</div>
      </div>
      <div className="max-h-[520px] overflow-auto scrollbar-thin">
        {rows.map((r) => {
          const active = r.s === symbol;
          return (
            <button
              key={r.s}
              onClick={() => setSymbol(r.s)}
              className={`w-full text-left px-3 py-2 border-b border-slate-900 hover:bg-slate-900/40 ${
                active ? "bg-slate-900/70" : ""
              }`}
            >
              <div className="flex items-center justify-between gap-2">
                <div className="text-xs font-bold text-slate-100">{r.s}</div>
                {active && <div className="text-[10px] text-indigo-300 font-bold">ACTIVE</div>}
              </div>
              <div className="text-[11px] text-slate-500 truncate">{r.n}</div>
            </button>
          );
        })}
      </div>
    </div>
  );
}
