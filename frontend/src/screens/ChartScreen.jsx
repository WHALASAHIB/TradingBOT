import React from "react";
import { useTrading } from "../context/TradingContext";
import PriceChart from "../components/PriceChart";

const timeframes = [
  { k: "1m", label: "1m" },
  { k: "5m", label: "5m" },
  { k: "15m", label: "15m" },
  { k: "1H", label: "1h" },
  { k: "4H", label: "4h" },
  { k: "1D", label: "D" },
  { k: "1W", label: "W" },
  { k: "1MO", label: "1M" }
];

export default function ChartScreen() {
  const { symbol, interval, setChartInterval, ohlc, market } = useTrading();

  return (
    <div className="space-y-3">
      <div className="tv-panel p-4">
        <div className="flex flex-col lg:flex-row lg:items-end lg:justify-between gap-3">
          <div>
            <div className="text-xs text-slate-400">Chart</div>
            <div className="text-2xl font-extrabold tracking-tight">
              {symbol} <span className="text-slate-500 text-base font-semibold">· simulated</span>
            </div>
            <div className="text-xs text-slate-400 mt-1">
              Last: <span className="text-slate-200 font-semibold">{market.last ?? market.price ?? "--"}</span>
              <span className="mx-2">·</span>
              Spread: <span className="text-slate-200 font-semibold">{market.spread ?? "--"}</span>
            </div>
          </div>
          <div className="text-[11px] text-slate-500">
            Tip: use the top bar symbol search, then pin a timeframe below (TradingView-style workflow).
          </div>
        </div>
      </div>

      <div className="sticky top-14 z-30 -mx-1 px-1">
        <div className="rounded-2xl border border-slate-800 bg-[#0b0e11]/85 backdrop-blur px-2 py-2 shadow-lg">
          <div className="flex items-center justify-between gap-2">
            <div className="text-[11px] font-extrabold text-slate-400 px-2">Timeframe</div>
            <div className="text-[11px] text-slate-500 px-2 hidden sm:block">interval: {interval}</div>
          </div>
          <div className="mt-2 flex gap-2 overflow-x-auto scrollbar-thin pb-1">
            {timeframes.map((i) => (
              <button
                key={i.k}
                onClick={() => setChartInterval(i.k)}
                className={`shrink-0 px-3 py-2 rounded-xl text-xs font-extrabold border transition ${
                  interval === i.k
                    ? "border-indigo-500/60 bg-indigo-500/10 text-indigo-200"
                    : "border-slate-800 bg-slate-950/40 text-slate-300 hover:bg-slate-900"
                }`}
              >
                {i.label}
              </button>
            ))}
          </div>
        </div>
      </div>

      <div className="h-[560px]">
        <PriceChart ohlc={ohlc} className="tv-panel p-3 h-full" heightPct={92} />
      </div>
    </div>
  );
}
