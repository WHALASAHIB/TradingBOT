import React, { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../api/axiosConfig";
import { apiErrorMessage } from "../util/apiError";
import toast from "react-hot-toast";

export default function StrategiesBrowseScreen() {
  const [q, setQ] = useState("");
  const [priceFilter, setPriceFilter] = useState("all"); // all | free | 30
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const params = new URLSearchParams();
      if (q.trim()) {
        params.set("q", q.trim());
      }
      if (priceFilter === "free") {
        params.set("pmax", "0");
      } else if (priceFilter === "30") {
        params.set("pmax", "30");
      }
      const qs = params.toString();
      const { data } = await api.get(qs ? `/strategies?${qs}` : "/strategies");
      setRows(Array.isArray(data?.strategies) ? data.strategies : []);
    } catch (e) {
      toast.error(apiErrorMessage(e, "Could not load strategies"));
      setRows([]);
    } finally {
      setLoading(false);
    }
  }, [q, priceFilter]);

  useEffect(() => {
    const t = setTimeout(load, 220);
    return () => clearTimeout(t);
  }, [load]);

  return (
    <div className="max-w-6xl mx-auto px-3 py-6 space-y-6">
      <div>
        <h1 className="text-xl font-extrabold tracking-tight text-slate-100">Strategy marketplace</h1>
        <p className="text-sm text-slate-400 mt-1 max-w-3xl">
          Browse simulated strategies (demo catalog). Layout inspired by open marketplaces such as{" "}
          <a className="text-indigo-300 hover:underline" href="https://alphainsider.com/search?p_max=0" target="_blank" rel="noreferrer">
            AlphaInsider
          </a>
          — this app does not load their data or endorse any vendor.
        </p>
      </div>

      <div className="flex flex-col lg:flex-row gap-3 lg:items-center">
        <div className="flex-1 flex items-center gap-2 rounded-xl border border-slate-800 bg-slate-950/60 px-3 py-2">
          <span className="text-xs font-bold text-slate-500">Search</span>
          <input
            value={q}
            onChange={(e) => setQ(e.target.value)}
            placeholder="Name, author, tag…"
            className="flex-1 bg-transparent text-sm outline-none placeholder:text-slate-600 text-slate-200"
          />
        </div>
        <div className="flex flex-wrap gap-2">
          {[
            { id: "all", label: "All prices" },
            { id: "free", label: "Free ($0)" },
            { id: "30", label: "≤ $30 / mo" }
          ].map((f) => (
            <button
              key={f.id}
              type="button"
              onClick={() => setPriceFilter(f.id)}
              className={`text-xs font-bold px-3 py-2 rounded-xl border transition ${
                priceFilter === f.id ? "border-indigo-500/60 bg-indigo-500/15 text-indigo-200" : "border-slate-800 text-slate-400 hover:border-slate-600"
              }`}
            >
              {f.label}
            </button>
          ))}
        </div>
      </div>

      {loading ? (
        <div className="text-sm text-slate-500 py-12 text-center">Loading strategies…</div>
      ) : (
        <div className="grid sm:grid-cols-2 xl:grid-cols-3 gap-3">
          {rows.map((s) => (
            <Link
              key={s.id}
              to={`/strategies/${encodeURIComponent(s.id)}?timeframe=year`}
              className="group rounded-2xl border border-slate-800 bg-slate-950/50 p-4 hover:border-indigo-500/40 hover:bg-slate-900/40 transition text-left block"
            >
              <div className="flex items-start justify-between gap-2">
                <div>
                  <div className="text-sm font-extrabold text-slate-100 group-hover:text-indigo-200 transition">{s.name}</div>
                  <div className="text-[11px] text-slate-500 mt-0.5">by {s.author}</div>
                </div>
                <span
                  className={`text-[10px] font-extrabold px-2 py-1 rounded-lg shrink-0 ${
                    Number(s.monthlyPrice) <= 0 ? "bg-emerald-500/15 text-emerald-300" : "bg-amber-500/15 text-amber-200"
                  }`}
                >
                  {Number(s.monthlyPrice) <= 0 ? "FREE" : `$${Number(s.monthlyPrice).toFixed(0)}/mo`}
                </span>
              </div>
              <p className="text-xs text-slate-400 mt-2 line-clamp-2">{s.summary}</p>
              <div className="mt-3 flex flex-wrap gap-1">
                {(s.tags || []).slice(0, 4).map((t) => (
                  <span key={t} className="text-[10px] px-2 py-0.5 rounded-full bg-slate-800 text-slate-400">
                    {t}
                  </span>
                ))}
              </div>
              <div className="mt-3 grid grid-cols-3 gap-2 text-[11px] text-slate-500">
                <div>
                  <div className="text-slate-600">Sharpe</div>
                  <div className="text-slate-200 font-semibold">{Number(s.sharpe).toFixed(2)}</div>
                </div>
                <div>
                  <div className="text-slate-600">Max DD</div>
                  <div className="text-slate-200 font-semibold">{Number(s.maxDrawdownPct).toFixed(1)}%</div>
                </div>
                <div>
                  <div className="text-slate-600">Win</div>
                  <div className="text-slate-200 font-semibold">{(Number(s.winRate) * 100).toFixed(0)}%</div>
                </div>
              </div>
            </Link>
          ))}
        </div>
      )}

      {!loading && rows.length === 0 && (
        <div className="text-center text-slate-500 text-sm py-10">No strategies match your filters.</div>
      )}
    </div>
  );
}
