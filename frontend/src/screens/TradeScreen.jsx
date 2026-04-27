import React from "react";
import { useTrading } from "../context/TradingContext";
import TradingControls from "../components/TradingControls";
import PositionsTable from "../components/PositionsTable";
import OrdersTable from "../components/OrdersTable";
import StrategyStylePanel from "../components/StrategyStylePanel";
import AutoEquityStopPanel from "../components/AutoEquityStopPanel";

export default function TradeScreen() {
  const { risk, autoActive, toggleAuto, placeTrade, closePosition, positions, orders, portfolio } = useTrading();

  return (
    <div className="space-y-4">
      <StrategyStylePanel />
      <AutoEquityStopPanel />
      <div className="tv-panel p-3 text-xs text-slate-400">
        Simulated ledger: equity <span className="text-slate-200 font-semibold">${Number(portfolio.equity || risk.portfolioValue || 0).toLocaleString()}</span>
        {" · "}
        unrealized <span className={Number(portfolio.unrealizedPnl) >= 0 ? "text-emerald-300" : "text-rose-300"}>
          ${Number(portfolio.unrealizedPnl || 0).toFixed(0)}
        </span>
        {" — "}updates live on quotes (WS) and after each fill.
      </div>
      <div className="grid lg:grid-cols-3 gap-4">
        <div className="lg:col-span-2 tv-panel p-4">
          <div className="flex items-center justify-between gap-3">
            <div>
              <div className="text-sm font-bold">Order Ticket</div>
              <div className="text-xs text-slate-400">Market-first prototype controls</div>
            </div>
            <button
              onClick={toggleAuto}
              className={`text-xs font-extrabold px-3 py-2 rounded-xl border transition ${
                autoActive ? "border-emerald-500/40 bg-emerald-500/10 text-emerald-200" : "border-slate-800 bg-slate-950 text-slate-300"
              }`}
            >
              AUTO: {autoActive ? "ON" : "OFF"}
            </button>
          </div>
          <div className="mt-4">
            <TradingControls maxPositionValue={risk.maxPositionValue || 0} onTrade={placeTrade} />
          </div>
        </div>

        <div className="tv-panel p-4">
          <div className="text-sm font-bold">Execution notes</div>
          <ul className="mt-3 text-xs text-slate-400 space-y-2 list-disc pl-4">
            <li>Spread/volatility filters can block trades (the toast shows the exact reason).</li>
            <li>Session daily-loss halt can block the bot but not manual tickets.</li>
            <li>
              Manual tickets use urgent mode: no same-side cooldown on the server, and the UI does not wait for a full data refresh before you can click again. Auto-trader entries (non-urgent) still use a light same-side guard.
            </li>
            <li>Close an open lot from the positions table — cash/equity update immediately after a fill.</li>
          </ul>
        </div>
      </div>

      <div className="grid lg:grid-cols-2 gap-4">
        <PositionsTable positions={positions} onClosePosition={closePosition} />
        <OrdersTable orders={orders} />
      </div>
    </div>
  );
}
