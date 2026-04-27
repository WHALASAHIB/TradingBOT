import React, { useEffect, useMemo, useState } from "react";
import api from "../api/axiosConfig";
import { useTrading } from "../context/TradingContext";
import MarketDataCard from "../components/MarketDataCard";
import SignalCard from "../components/SignalCard";
import PriceChart from "../components/PriceChart";
import StrategyStylePanel from "../components/StrategyStylePanel";

export default function HomeScreen() {
  const { market, signal, ohlc, risk, orders, positions, symbol, interval } = useTrading();
  const [indices, setIndices] = useState([]);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const { data } = await api.get("/market/dashboard-tape");
        if (!cancelled && Array.isArray(data.indices)) {
          setIndices(data.indices);
        }
      } catch {
        if (!cancelled) {
          setIndices([]);
        }
      }
    })();
    const id = setInterval(async () => {
      try {
        const { data } = await api.get("/market/dashboard-tape");
        if (!cancelled && Array.isArray(data.indices)) {
          setIndices(data.indices);
        }
      } catch {
        /* ignore */
      }
    }, 8000);
    return () => {
      cancelled = true;
      clearInterval(id);
    };
  }, []);

  const kpis = useMemo(() => [
    { label: "Portfolio", value: `$${Number(risk.portfolioValue || 0).toLocaleString()}` },
    { label: "Exposure", value: `$${Number(risk.currentExposure || 0).toLocaleString()}` },
    { label: "Orders", value: orders.length },
    { label: "Positions", value: positions.length }
  ], [risk, orders, positions]);

  return (
    <div className="space-y-4">
      <StrategyStylePanel />
      <div className="tv-panel p-6">
        <div className="flex flex-col lg:flex-row lg:items-end lg:justify-between gap-4">
          <div>
            <div className="text-xs font-bold text-indigo-300">Where the world does markets (demo)</div>
            <h1 className="mt-2 text-3xl lg:text-4xl font-extrabold tracking-tight">
              The best trades require research, then commitment.
            </h1>
            <p className="mt-2 text-sm text-slate-400 max-w-2xl">
              This is a presentation UI inspired by TradingView’s information density: a dark terminal workspace,
              a chart-first layout, and a watchlist rail for quick context switching.
            </p>
          </div>
          <div className="flex gap-2">
            <div className="tv-panel px-3 py-2 text-xs text-slate-300">
              Symbol <span className="text-white font-bold">{symbol}</span>
            </div>
            <div className="tv-panel px-3 py-2 text-xs text-slate-300">
              Interval <span className="text-white font-bold">{interval}</span>
            </div>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3">
        {kpis.map((kpi) => (
          <div key={kpi.label} className="tv-panel p-3">
            <p className="text-xs text-slate-400">{kpi.label}</p>
            <p className="text-lg font-semibold mt-1">{kpi.value}</p>
          </div>
        ))}
      </div>

      <div className="grid lg:grid-cols-3 gap-4">
        <MarketDataCard market={market} />
        <SignalCard signal={signal} />
        <div className="tv-panel p-4">
          <div className="text-sm font-bold">Market summary</div>
          <div className="mt-3 space-y-2 text-xs text-slate-300">
            {(indices.length ? indices : [
              { label: "S&P 500", ticker: "SPX", changePct: 0 },
              { label: "Nasdaq 100", ticker: "NDX", changePct: 0 },
              { label: "Gold", ticker: "GC", changePct: 0 }
            ]).map((ix) => (
              <div key={ix.ticker} className="flex justify-between border border-slate-800 rounded-xl px-3 py-2">
                <span>{ix.label}</span>
                <span className={Number(ix.changePct) >= 0 ? "text-emerald-400 font-semibold" : "text-rose-400 font-semibold"}>
                  {ix.ticker} {Number(ix.changePct).toFixed(2)}%
                </span>
              </div>
            ))}
          </div>
          <div className="mt-3 text-[11px] text-slate-500">Simulated index tape from /api/market/dashboard-tape (refreshes).</div>
        </div>
      </div>

      <PriceChart ohlc={ohlc} />
    </div>
  );
}
