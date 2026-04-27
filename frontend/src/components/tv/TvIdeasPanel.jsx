import React from "react";
import { useNavigate } from "react-router-dom";

const ideas = [
  { title: "Momentum + mean reversion hybrid", author: "DemoDesk", tag: "Education", route: "/analyze" },
  { title: "Risk-first sizing for small accounts", author: "RiskLab", tag: "Risk", route: "/trade" },
  { title: "Backtest sanity checks before going live", author: "QuantNotes", tag: "Process", route: "/analyze" }
];

export default function TvIdeasPanel() {
  const navigate = useNavigate();

  return (
    <div className="rounded-2xl border border-slate-800 bg-[#0b0e11] overflow-hidden">
      <div className="px-3 py-2 border-b border-slate-800 flex items-center justify-between">
        <div className="text-xs font-bold text-slate-200">Editors’ picks</div>
        <div className="text-[11px] text-slate-500">Click → screen</div>
      </div>
      <div className="p-3 space-y-2">
        {ideas.map((i) => (
          <button
            key={i.title}
            type="button"
            onClick={() => navigate(i.route)}
            className="w-full text-left rounded-xl border border-slate-800 bg-slate-950/40 p-3 hover:bg-slate-900/40 transition"
          >
            <div className="text-xs font-semibold text-slate-100">{i.title}</div>
            <div className="mt-1 text-[11px] text-slate-500">
              by <span className="text-slate-300">{i.author}</span> · <span className="text-indigo-300">{i.tag}</span>
            </div>
          </button>
        ))}
      </div>
    </div>
  );
}
