import React from "react";
import { useChartTools } from "../../context/ChartToolsContext";

const Tool = ({ title, active, onClick, children }) => (
  <button
    type="button"
    title={title}
    onClick={onClick}
    className={`h-10 w-10 rounded-xl border flex items-center justify-center transition ${
      active
        ? "border-indigo-500/60 bg-indigo-500/10 text-indigo-200"
        : "border-slate-800 bg-slate-950/40 text-slate-300 hover:bg-slate-900"
    }`}
  >
    {children}
  </button>
);

export default function TvLeftRail() {
  const { tool, setTool, clearDrawings, setSettingsOpen } = useChartTools();

  return (
    <div className="w-[52px] shrink-0 border-r border-slate-800/80 bg-[#0b0e11] flex flex-col items-center py-3 gap-2">
      <Tool title="Crosshair (default)" active={tool === "cross"} onClick={() => setTool("cross")}>
        ✚
      </Tool>
      <Tool title="Trend line — click chart twice" active={tool === "trend"} onClick={() => setTool("trend")}>
        ╱
      </Tool>
      <Tool title="Fib retracement — click low then high on chart" active={tool === "fib"} onClick={() => setTool("fib")}>
        ⌒
      </Tool>
      <Tool title="Text label on bar" active={tool === "text"} onClick={() => setTool("text")}>
        T
      </Tool>
      <div className="flex-1" />
      <Tool title="Chart settings" active={tool === "settings"} onClick={() => { setTool("settings"); setSettingsOpen(true); }}>
        ⚙
      </Tool>
      <button
        type="button"
        title="Clear drawings"
        onClick={clearDrawings}
        className="text-[10px] font-bold text-slate-500 hover:text-rose-300 px-1"
      >
        CLR
      </button>
    </div>
  );
}
