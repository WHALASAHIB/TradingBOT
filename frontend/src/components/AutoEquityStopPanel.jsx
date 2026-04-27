import React, { useEffect, useState } from "react";
import toast from "react-hot-toast";
import { useTrading } from "../context/TradingContext";
import { apiErrorMessage } from "../util/apiError";

export default function AutoEquityStopPanel() {
  const { autoTrade, saveEquityStops, clearEquityStops } = useTrading();
  const [profitIn, setProfitIn] = useState("");
  const [lossIn, setLossIn] = useState("");

  useEffect(() => {
    setProfitIn(autoTrade.profitStopUsd != null ? String(autoTrade.profitStopUsd) : "");
    setLossIn(autoTrade.lossStopUsd != null ? String(autoTrade.lossStopUsd) : "");
  }, [autoTrade.profitStopUsd, autoTrade.lossStopUsd]);

  const anchor = autoTrade.equityStopAnchor;
  const pl = autoTrade.plVsAnchorUsd;
  const msg = autoTrade.equityStopMessage;

  return (
    <div className="tv-panel p-4 space-y-3">
      <div>
        <div className="text-sm font-bold">Auto-trader dollar stops</div>
        <p className="text-xs text-slate-400 mt-1">
          When you save, the server anchors to <span className="text-slate-300">current equity</span>. Only the bot turns off when P/L vs that anchor hits your thresholds; manual orders still work.
        </p>
      </div>

      {(anchor != null || msg) && (
        <div className="text-[11px] text-slate-500 space-y-1 rounded-lg border border-slate-800 bg-slate-950/60 p-2">
          {anchor != null && (
            <>
              <div>
                <span className="text-slate-400">Anchor equity:</span>{" "}
                <span className="text-slate-200">${Number(anchor).toLocaleString()}</span>
              </div>
              <div>
                <span className="text-slate-400">P/L vs anchor:</span>{" "}
                <span className={Number(pl) >= 0 ? "text-emerald-300" : "text-rose-300"}>
                  {pl == null ? "—" : `$${Number(pl).toLocaleString()}`}
                </span>
              </div>
            </>
          )}
          {msg && <div className="text-amber-200/90 pt-1 border-t border-slate-800 mt-1">{msg}</div>}
        </div>
      )}

      <div className="grid sm:grid-cols-2 gap-2">
        <label className="block text-[11px] text-slate-400">
          Stop auto after profit (USD)
          <input
            type="number"
            min="0"
            step="1"
            value={profitIn}
            onChange={(e) => setProfitIn(e.target.value)}
            placeholder="e.g. 10000"
            className="mt-1 w-full rounded-lg border border-slate-800 bg-slate-950 px-2 py-1.5 text-xs text-slate-200"
          />
        </label>
        <label className="block text-[11px] text-slate-400">
          Stop auto after loss (USD)
          <input
            type="number"
            min="0"
            step="1"
            value={lossIn}
            onChange={(e) => setLossIn(e.target.value)}
            placeholder="e.g. 20000"
            className="mt-1 w-full rounded-lg border border-slate-800 bg-slate-950 px-2 py-1.5 text-xs text-slate-200"
          />
        </label>
      </div>

      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          className="text-xs font-extrabold px-3 py-2 rounded-xl border border-indigo-500/40 bg-indigo-500/10 text-indigo-200"
          onClick={async () => {
            try {
              await saveEquityStops(profitIn, lossIn);
              if (profitIn === "" && lossIn === "") {
                toast.success("Stops cleared (no thresholds set).");
              } else {
                toast.success("Saved — anchor reset to current equity.");
              }
            } catch (e) {
              toast.error(apiErrorMessage(e, "Save failed"));
            }
          }}
        >
          Save stops
        </button>
        <button
          type="button"
          className="text-xs font-semibold px-3 py-2 rounded-xl border border-slate-700 text-slate-300"
          onClick={async () => {
            try {
              await clearEquityStops();
              setProfitIn("");
              setLossIn("");
              toast.success("Cleared profit/loss targets and anchor.");
            } catch (e) {
              toast.error(apiErrorMessage(e, "Clear failed"));
            }
          }}
        >
          Clear all
        </button>
      </div>
    </div>
  );
}
