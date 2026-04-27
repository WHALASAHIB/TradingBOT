import React, { createContext, useCallback, useContext, useMemo, useState } from "react";

const ChartToolsContext = createContext(null);

export function ChartToolsProvider({ children }) {
  const [tool, setTool] = useState("cross");
  const [trendDraft, setTrendDraft] = useState(null);
  const [trendLines, setTrendLines] = useState([]);
  const [fibDraft, setFibDraft] = useState(null);
  const [fibZones, setFibZones] = useState([]);
  const [chartLabels, setChartLabels] = useState([]);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [showSma50, setShowSma50] = useState(true);
  const [showSma200, setShowSma200] = useState(true);

  const registerChartClick = useCallback(
    (timeKey, close, index) => {
      if (tool === "settings") {
        setSettingsOpen(true);
        return;
      }
      if (tool === "text") {
        const label = window.prompt("Label for this bar (simulated annotation):", "Note");
        if (label) {
          setChartLabels((prev) => [...prev.slice(-7), { timeKey, label }]);
        }
        return;
      }
      if (tool === "trend") {
        if (!trendDraft) {
          setTrendDraft({ timeKey, close, index });
        } else {
          setTrendLines((prev) => [...prev.slice(-4), { a: trendDraft, b: { timeKey, close, index } }]);
          setTrendDraft(null);
        }
        return;
      }
      if (tool === "fib") {
        if (!fibDraft) {
          setFibDraft({ timeKey, close, index });
        } else {
          const lo = Math.min(fibDraft.close, close);
          const hi = Math.max(fibDraft.close, close);
          const levels = [0, 0.382, 0.5, 0.618, 1].map((r) => ({
            ratio: r,
            y: hi - (hi - lo) * r,
            label: `${Math.round(r * 100)}%`
          }));
          setFibZones((prev) => [...prev.slice(-1), { lo, hi, levels }]);
          setFibDraft(null);
        }
      }
    },
    [tool, trendDraft, fibDraft]
  );

  const clearDrawings = useCallback(() => {
    setTrendLines([]);
    setFibZones([]);
    setChartLabels([]);
    setTrendDraft(null);
    setFibDraft(null);
  }, []);

  const value = useMemo(
    () => ({
      tool,
      setTool,
      trendLines,
      fibZones,
      chartLabels,
      registerChartClick,
      clearDrawings,
      settingsOpen,
      setSettingsOpen,
      showSma50,
      setShowSma50,
      showSma200,
      setShowSma200
    }),
    [
      tool,
      trendLines,
      fibZones,
      chartLabels,
      registerChartClick,
      clearDrawings,
      settingsOpen,
      setSettingsOpen,
      showSma50,
      setShowSma50,
      showSma200,
      setShowSma200
    ]
  );

  return <ChartToolsContext.Provider value={value}>{children}</ChartToolsContext.Provider>;
}

export function useChartTools() {
  const ctx = useContext(ChartToolsContext);
  if (!ctx) {
    throw new Error("useChartTools must be used within ChartToolsProvider");
  }
  return ctx;
}
