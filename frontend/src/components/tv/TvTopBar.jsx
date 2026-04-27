import React, { useEffect, useState } from "react";
import { NavLink, useNavigate } from "react-router-dom";
import toast from "react-hot-toast";
import { useTrading } from "../../context/TradingContext";
import PortfolioRibbon from "../PortfolioRibbon";

const linkClass = ({ isActive }) =>
  `px-3 py-2 rounded-lg text-sm font-semibold transition ${
    isActive ? "bg-slate-800 text-white" : "text-slate-300 hover:text-white hover:bg-slate-800/60"
  }`;

export default function TvTopBar() {
  const navigate = useNavigate();
  const { symbol, setSymbol, apiConnected, wsConnected } = useTrading();
  const connected = apiConnected && wsConnected;
  const [query, setQuery] = useState(symbol);

  useEffect(() => {
    setQuery(symbol);
  }, [symbol]);

  const applySymbol = () => {
    const next = (query || "").trim().toUpperCase();
    if (!/^[A-Z0-9.\-]{1,12}$/.test(next)) {
      toast.error("Invalid symbol");
      return;
    }
    setSymbol(next);
    navigate("/chart");
    toast.success(`Symbol set to ${next}`);
  };

  return (
    <div className="sticky top-0 z-40 border-b border-slate-800/80 bg-[#0b0e11]/90 backdrop-blur">
      <div className="max-w-[1600px] mx-auto">
      <div className="px-3 py-2 flex items-center gap-3">
        <div className="flex items-center gap-2 min-w-[220px]">
          <div className="h-9 w-9 rounded-xl bg-gradient-to-br from-indigo-500 to-fuchsia-500 shadow-lg" />
          <div>
            <div className="text-sm font-extrabold tracking-tight">TradingView‑style Bot</div>
            <div className="text-[11px] text-slate-400">Simulated markets · Spring Boot backend</div>
          </div>
        </div>

        <div className="hidden md:flex items-center gap-1 justify-center">
          <NavLink to="/" className={linkClass} end>
            Home
          </NavLink>
          <NavLink to="/chart" className={linkClass}>
            Chart
          </NavLink>
          <NavLink to="/trade" className={linkClass}>
            Trade
          </NavLink>
          <NavLink to="/analyze" className={linkClass}>
            Analyze
          </NavLink>
          <NavLink to="/community" className={linkClass}>
            Community
          </NavLink>
          <NavLink to="/finviz" className={linkClass}>
            Finviz
          </NavLink>
          <NavLink to="/strategies" className={linkClass}>
            Strategies
          </NavLink>
        </div>

        <div className="hidden lg:flex flex-1 max-w-md mx-3">
          <div className="w-full flex items-center gap-2 rounded-xl border border-slate-800 bg-slate-950/40 px-2 py-1">
            <span className="text-[11px] font-extrabold text-slate-500 pl-1">Q</span>
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value.toUpperCase())}
              onKeyDown={(e) => e.key === "Enter" && applySymbol()}
              placeholder="Search symbol (e.g. AAPL)"
              className="w-full bg-transparent text-sm outline-none placeholder:text-slate-600"
            />
            <button
              onClick={applySymbol}
              className="text-xs font-extrabold px-3 py-1 rounded-lg bg-indigo-600 hover:bg-indigo-500 transition"
            >
              Go
            </button>
          </div>
        </div>

        <div className="ml-auto flex items-center gap-2">
          <div className="hidden xl:block text-xs text-slate-400 px-2 py-1 rounded-lg bg-slate-900/60 border border-slate-800">
            Symbol <span className="text-slate-100 font-semibold">{symbol}</span>
          </div>
          <span
            className={`text-xs font-bold px-2 py-1 rounded-full border ${
              connected ? "border-emerald-500/40 text-emerald-300" : "border-rose-500/40 text-rose-300"
            }`}
          >
            {connected ? "LIVE" : "OFFLINE"}
          </span>
        </div>
      </div>
      <PortfolioRibbon />
      </div>

      <div className="md:hidden px-3 pb-2 flex gap-1 overflow-x-auto scrollbar-thin">
        <NavLink to="/" className={linkClass} end>
          Home
        </NavLink>
        <NavLink to="/chart" className={linkClass}>
          Chart
        </NavLink>
        <NavLink to="/trade" className={linkClass}>
          Trade
        </NavLink>
        <NavLink to="/analyze" className={linkClass}>
          Analyze
        </NavLink>
        <NavLink to="/community" className={linkClass}>
          Community
        </NavLink>
        <NavLink to="/finviz" className={linkClass}>
          Finviz
        </NavLink>
        <NavLink to="/strategies" className={linkClass}>
          Strategies
        </NavLink>
      </div>

      <div className="lg:hidden px-3 pb-3">
        <div className="flex items-center gap-2 rounded-xl border border-slate-800 bg-slate-950/40 px-2 py-1">
          <span className="text-[11px] font-extrabold text-slate-500 pl-1">Q</span>
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value.toUpperCase())}
            onKeyDown={(e) => e.key === "Enter" && applySymbol()}
            placeholder="Search symbol"
            className="w-full bg-transparent text-sm outline-none placeholder:text-slate-600"
          />
          <button onClick={applySymbol} className="text-xs font-extrabold px-3 py-1 rounded-lg bg-indigo-600">
            Go
          </button>
        </div>
      </div>
    </div>
  );
}
