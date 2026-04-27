import React, { useState } from "react";

export default function PositionsTable({ positions, onClosePosition }) {
  const [busy, setBusy] = useState(null);
  return (
    <div className="tv-panel p-4 overflow-auto scrollbar-thin">
      <h2 className="font-semibold mb-2">Open Positions</h2>
      <p className="text-xs text-slate-500 mb-2">
        Use <span className="text-slate-300">Close</span> to exit the whole position at the simulated market. Cash and equity refresh right after (and on each live quote).
      </p>
      <table className="w-full text-sm">
        <thead>
          <tr className="text-slate-400 text-left">
            <th className="py-2">Symbol</th>
            <th>Qty</th>
            <th>Entry</th>
            <th>Current</th>
            <th>P&L</th>
            <th className="text-right">Actions</th>
          </tr>
        </thead>
        <tbody>
          {positions.length === 0 && (
            <tr>
              <td colSpan="6" className="py-4 text-slate-500">
                No open positions.
              </td>
            </tr>
          )}
          {positions.map((p) => (
            <tr key={p.id || p.symbol} className="border-t border-slate-800/70">
              <td className="py-2 font-semibold">{p.symbol}</td>
              <td>{p.quantity}</td>
              <td>{p.entryPrice}</td>
              <td>{p.currentPrice}</td>
              <td className={p.unrealizedPnl >= 0 ? "text-emerald-400 font-semibold" : "text-rose-400 font-semibold"}>
                {Number(p.unrealizedPnl || 0).toFixed(2)}
              </td>
              <td className="text-right py-2">
                {p.quantity !== 0 && typeof onClosePosition === "function" ? (
                  <button
                    type="button"
                    disabled={busy === p.symbol}
                    onClick={async () => {
                      setBusy(p.symbol);
                      try {
                        await onClosePosition(p.symbol);
                      } finally {
                        setBusy(null);
                      }
                    }}
                    className="text-xs font-semibold px-2 py-1 rounded-lg bg-amber-600/90 hover:bg-amber-500 text-white disabled:opacity-50"
                  >
                    {busy === p.symbol ? "…" : "Close"}
                  </button>
                ) : (
                  <span className="text-slate-600">—</span>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
