import React from "react";
import { useTrading } from "../context/TradingContext";

function money(n, signed) {
  if (n == null || Number.isNaN(Number(n))) {
    return "—";
  }
  const v = Number(n);
  const sign = signed && v > 0 ? "+" : signed && v < 0 ? "-" : "";
  const abs = Math.abs(v).toLocaleString(undefined, { maximumFractionDigits: 0 });
  return `${sign}$${abs}`;
}

export default function PortfolioRibbon() {
  const { portfolio } = useTrading();
  if (!portfolio || Object.keys(portfolio).length === 0) {
    return null;
  }
  const u = Number(portfolio.unrealizedPnl || 0);
  const day = Number(portfolio.dayPnl ?? 0);
  return (
    <div className="border-t border-slate-800/80 bg-slate-950/50 px-3 py-1.5 flex flex-wrap items-center gap-x-4 gap-y-1 text-[11px]">
      <span className="text-slate-500">Sim portfolio</span>
      <span className="text-slate-400">
        Cash <b className="text-slate-100">{money(portfolio.cash, false)}</b>
      </span>
      <span className="text-slate-400">
        Equity <b className="text-slate-100">{money(portfolio.equity, false)}</b>
      </span>
      <span className="text-slate-400">
        Mkt value <b className="text-slate-100">{money(portfolio.positionsMarketValue, false)}</b>
      </span>
      <span className="text-slate-400">
        Unrealized <b className={u >= 0 ? "text-emerald-300" : "text-rose-300"}>{money(u, true)}</b>
      </span>
      <span className="text-slate-400">
        Realized <b className="text-slate-100">{money(portfolio.realizedPnl, true)}</b>
      </span>
      <span className="text-slate-400">
        Session Δ <b className={day >= 0 ? "text-emerald-300" : "text-rose-300"}>{money(day, true)}</b>
      </span>
    </div>
  );
}
