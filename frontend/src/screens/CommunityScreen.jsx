import React, { useEffect, useState } from "react";
import api from "../api/axiosConfig";
import TvIdeasPanel from "../components/tv/TvIdeasPanel";

export default function CommunityScreen() {
  const [indices, setIndices] = useState([]);

  useEffect(() => {
    let cancelled = false;
    const load = async () => {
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
    };
    load();
    const id = setInterval(load, 10000);
    return () => {
      cancelled = true;
      clearInterval(id);
    };
  }, []);

  const tiles = indices.length
    ? indices.map((ix) => ({ title: ix.label, sub: ix.ticker, detail: `${Number(ix.changePct).toFixed(2)}%` }))
    : [
        { title: "Indices", sub: "SPX · NDX · DAX", detail: "loading…" },
        { title: "Crypto", sub: "BTC · ETH", detail: "sim" },
        { title: "Futures", sub: "CL · NG · GC", detail: "sim" },
        { title: "Forex", sub: "DXY", detail: "sim" }
      ];

  return (
    <div className="space-y-4">
      <div className="tv-panel p-4">
        <div className="text-sm font-bold">Community</div>
        <div className="text-xs text-slate-400 mt-1">
          TradingView’s community surface is idea-first. This screen mirrors that layout with curated “ideas” cards.
        </div>
      </div>

      <div className="grid lg:grid-cols-2 gap-4">
        <TvIdeasPanel />
        <div className="tv-panel p-4">
          <div className="text-sm font-bold">Markets snapshot</div>
          <div className="mt-3 grid sm:grid-cols-2 gap-2 text-xs">
            {tiles.map((x) => (
              <div key={x.title} className="border border-slate-800 rounded-xl p-3">
                <div className="text-slate-400">{x.title}</div>
                <div className="mt-2 font-bold text-slate-100">{x.sub}</div>
                <div className={`mt-1 text-[11px] ${String(x.detail).startsWith("-") ? "text-rose-400" : "text-emerald-400"}`}>{x.detail}</div>
              </div>
            ))}
          </div>
          <div className="mt-3 text-[11px] text-slate-500">Index row uses /api/market/dashboard-tape when available.</div>
        </div>
      </div>
    </div>
  );
}
