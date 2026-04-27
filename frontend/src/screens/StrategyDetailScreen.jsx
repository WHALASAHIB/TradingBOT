import React, { useEffect, useMemo, useState } from "react";
import { Link, useNavigate, useParams, useSearchParams } from "react-router-dom";
import {
  ResponsiveContainer,
  LineChart,
  Line,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  ReferenceLine
} from "recharts";
import toast from "react-hot-toast";
import api from "../api/axiosConfig";
import { apiErrorMessage } from "../util/apiError";
import { useTrading } from "../context/TradingContext";

const TIMES = [
  { id: "week", label: "Week" },
  { id: "month", label: "Month" },
  { id: "year", label: "Year" }
];

export default function StrategyDetailScreen() {
  const { id: rawId } = useParams();
  const id = rawId ? decodeURIComponent(rawId) : "";
  const [searchParams, setSearchParams] = useSearchParams();
  const tf = searchParams.get("timeframe") || "year";
  const navigate = useNavigate();
  const { applyCustomStrategy } = useTrading();
  const [detail, setDetail] = useState(null);
  const [loading, setLoading] = useState(true);
  const [applying, setApplying] = useState(false);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      if (!id) {
        return;
      }
      setLoading(true);
      try {
        const { data } = await api.get(`/strategies/${encodeURIComponent(id)}`);
        if (!cancelled) {
          setDetail(data && typeof data === "object" ? data : null);
        }
      } catch (e) {
        if (!cancelled) {
          toast.error(apiErrorMessage(e, "Strategy not found"));
          setDetail(null);
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [id]);

  const setTf = (next) => {
    const p = new URLSearchParams(searchParams);
    p.set("timeframe", next);
    setSearchParams(p, { replace: true });
  };

  const perf = detail?.performance?.[tf];
  const chartData = useMemo(() => {
    const pts = Array.isArray(perf?.points) ? perf.points : [];
    return pts.map((p) => ({ step: p.t, equity: p.equity }));
  }, [perf]);

  const retPct = perf?.returnPct;

  const onUse = async () => {
    if (!id) {
      return;
    }
    setApplying(true);
    try {
      await applyCustomStrategy(id);
      toast.success("Bot is now using this strategy");
      navigate("/trade");
    } catch (e) {
      toast.error(apiErrorMessage(e, "Could not apply strategy"));
    } finally {
      setApplying(false);
    }
  };

  if (loading) {
    return (
      <div className="max-w-4xl mx-auto px-3 py-16 text-center text-slate-500 text-sm">
        Loading strategy…
      </div>
    );
  }

  if (!detail) {
    return (
      <div className="max-w-4xl mx-auto px-3 py-16 text-center space-y-4">
        <p className="text-slate-400">This strategy does not exist.</p>
        <Link to="/strategies" className="text-indigo-300 text-sm font-semibold hover:underline">
          ← Back to marketplace
        </Link>
      </div>
    );
  }

  return (
    <div className="max-w-4xl mx-auto px-3 py-6 space-y-6">
      <div className="text-[11px] text-slate-500">
        <Link to="/strategies" className="text-indigo-300 hover:underline font-semibold">
          ← Marketplace
        </Link>
        <span className="mx-2 text-slate-700">/</span>
        <span className="text-slate-400">{detail.name}</span>
      </div>

      <div className="flex flex-col sm:flex-row sm:items-start sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-100 tracking-tight">{detail.name}</h1>
          <p className="text-sm text-slate-400 mt-1">
            by <span className="text-slate-300">{detail.author}</span>
            <span className="mx-2 text-slate-600">·</span>
            <span className={Number(detail.monthlyPrice) <= 0 ? "text-emerald-400" : "text-amber-300"}>
              {Number(detail.monthlyPrice) <= 0 ? "Free" : `$${Number(detail.monthlyPrice).toFixed(0)}/month (demo)`}
            </span>
          </p>
        </div>
        <button
          type="button"
          disabled={applying}
          onClick={onUse}
          className="shrink-0 rounded-xl bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white text-sm font-extrabold px-5 py-3 transition"
        >
          {applying ? "Applying…" : "Use this strategy for bot"}
        </button>
      </div>

      <p className="text-sm text-slate-300 leading-relaxed">{detail.description}</p>

      <div className="flex flex-wrap gap-2">
        {(detail.tags || []).map((t) => (
          <span key={t} className="text-xs px-3 py-1 rounded-full bg-slate-800 text-slate-300 border border-slate-700">
            {t}
          </span>
        ))}
      </div>

      <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
        {[
          ["Sharpe", Number(detail.sharpe).toFixed(2)],
          ["Max drawdown", `${Number(detail.maxDrawdownPct).toFixed(1)}%`],
          ["Win rate", `${(Number(detail.winRate) * 100).toFixed(0)}%`],
          ["Trades / yr", String(detail.tradesPerYear ?? "—")]
        ].map(([k, v]) => (
          <div key={k} className="rounded-xl border border-slate-800 bg-slate-950/60 p-3">
            <div className="text-[10px] uppercase tracking-wide text-slate-500 font-bold">{k}</div>
            <div className="text-lg font-extrabold text-slate-100 mt-1">{v}</div>
          </div>
        ))}
      </div>

      <div className="rounded-2xl border border-slate-800 bg-slate-950/40 p-4">
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <div className="text-sm font-bold text-slate-200">Simulated performance</div>
          <div className="flex rounded-xl border border-slate-800 overflow-hidden">
            {TIMES.map((t) => (
              <button
                key={t.id}
                type="button"
                onClick={() => setTf(t.id)}
                className={`text-xs font-bold px-4 py-2 transition ${
                  tf === t.id ? "bg-indigo-500/20 text-indigo-200" : "text-slate-400 hover:bg-slate-800/60"
                }`}
              >
                {t.label}
              </button>
            ))}
          </div>
        </div>
        <div className="h-64 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={chartData} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="step" tick={{ fill: "#64748b", fontSize: 11 }} />
              <YAxis domain={["auto", "auto"]} tick={{ fill: "#64748b", fontSize: 11 }} width={44} />
              <Tooltip
                contentStyle={{ background: "#0f172a", border: "1px solid #334155", borderRadius: 12 }}
                labelStyle={{ color: "#94a3b8" }}
                formatter={(v) => [`$${Number(v).toFixed(2)}`, "Equity"]}
              />
              <ReferenceLine y={100} stroke="#475569" strokeDasharray="4 4" />
              <Line type="monotone" dataKey="equity" stroke="#818cf8" strokeWidth={2} dot={false} name="Equity (index)" />
            </LineChart>
          </ResponsiveContainer>
        </div>
        <div className="mt-2 text-xs text-slate-500">
          Demo curve only (seeded random walk). Period return (sim):{" "}
          <span className={Number(retPct) >= 0 ? "text-emerald-400 font-bold" : "text-rose-400 font-bold"}>
            {retPct == null ? "—" : `${Number(retPct) >= 0 ? "+" : ""}${Number(retPct).toFixed(2)}%`}
          </span>
        </div>
      </div>

      <div className="text-[11px] text-slate-600 border-t border-slate-800/80 pt-4">
        Detail layout inspired by strategy pages such as{" "}
        <a
          className="text-slate-500 hover:text-indigo-300"
          href="https://alphainsider.com/strategy/MfZU6fLIEvHXgZA1rmtS_?timeframe=year"
          target="_blank"
          rel="noreferrer"
        >
          AlphaInsider strategy view
        </a>
        . Applying a row updates RSI gates, auto size, and risk preset in this simulator.
      </div>
    </div>
  );
}
