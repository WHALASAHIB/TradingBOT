import React from "react";

function money(n) {
  return `$${Number(n).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

/**
 * Plain-language gain/loss on the position for this fill, plus exact cash in/out (simulated fees included).
 */
function formatOutcome(o) {
  if (o.status !== "FILLED") {
    return { lines: [{ text: "—", className: "text-slate-500" }] };
  }
  const cashRaw = o.cashFlowUsd;
  const hasCash = cashRaw !== null && cashRaw !== undefined && Number.isFinite(Number(cashRaw));
  const cash = hasCash ? Number(cashRaw) : null;
  const cashLine =
    cash != null
      ? {
          text: cash >= 0 ? `Cash in: ${money(cash)}` : `Cash out: ${money(Math.abs(cash))}`,
          className: "text-[10px] text-slate-500 mt-0.5"
        }
      : null;

  const r = o.realizedPnl;
  if (r != null && r !== undefined) {
    const n = Number(r);
    if (n > 0) {
      return {
        lines: [{ text: `You gained ${money(n)}`, className: "text-emerald-300 font-semibold" }, cashLine].filter(Boolean)
      };
    }
    if (n < 0) {
      return {
        lines: [{ text: `You lost ${money(Math.abs(n))}`, className: "text-rose-300 font-semibold" }, cashLine].filter(Boolean)
      };
    }
    return {
      lines: [{ text: `Breakeven on this fill (${money(0)})`, className: "text-slate-400" }, cashLine].filter(Boolean)
    };
  }

  if (cash != null) {
    if (cash < 0) {
      return {
        lines: [
          { text: `Paid ${money(Math.abs(cash))}`, className: "text-slate-200 font-medium" },
          { text: "No gain/loss yet — opens or adds to a holding.", className: "text-[10px] text-slate-500 mt-0.5" }
        ]
      };
    }
    return {
      lines: [
        { text: `Received ${money(cash)}`, className: "text-slate-200 font-medium" },
        { text: "No gain/loss yet — P/L shows when you cover or flatten.", className: "text-[10px] text-slate-500 mt-0.5" }
      ]
    };
  }

  return { lines: [{ text: "—", className: "text-slate-500" }] };
}

export default function OrdersTable({ orders }) {
  return (
    <div className="tv-panel p-4 overflow-auto scrollbar-thin">
      <h2 className="font-semibold mb-2">Order History</h2>
      <p className="text-[11px] text-slate-500 mb-2">
        Each row shows what you <span className="text-slate-400">gained or lost on the position</span> when that fill closes
        or reduces risk (long sale / short cover). Opening buys show <span className="text-slate-400">exact cash paid</span>;
        opening sells show <span className="text-slate-400">cash received</span>. Cash figures include the demo fee multipliers.
      </p>
      <table className="w-full text-sm">
        <thead>
          <tr className="text-slate-400 text-left">
            <th className="py-2">Time</th>
            <th>Side</th>
            <th>Qty</th>
            <th>Price</th>
            <th>Gain / loss</th>
            <th>Status</th>
          </tr>
        </thead>
        <tbody>
          {orders.length === 0 && (
            <tr>
              <td colSpan="6" className="py-4 text-slate-500">
                No orders yet.
              </td>
            </tr>
          )}
          {orders.map((o) => {
            const out = formatOutcome(o);
            return (
              <tr key={o.id} className="border-t border-slate-800/70">
                <td className="py-2 align-top">{new Date(o.createdAt).toLocaleTimeString()}</td>
                <td
                  className={`align-top ${o.side === "BUY" ? "text-emerald-400 font-semibold" : "text-rose-400 font-semibold"}`}
                >
                  {o.side}
                </td>
                <td className="align-top">{o.quantity}</td>
                <td className="align-top">{o.price}</td>
                <td className="align-top pr-2">
                  {out.lines.map((line, i) => (
                    <div key={i} className={line.className}>
                      {line.text}
                    </div>
                  ))}
                </td>
                <td className="align-top">
                  <span className="text-xs px-2 py-1 rounded-full bg-slate-800">{o.status}</span>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
