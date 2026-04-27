import React from "react";
import { useTrading } from "../context/TradingContext";
import BacktestPanel from "../components/BacktestPanel";
import RiskPanel from "../components/RiskPanel";
import StrategyStylePanel from "../components/StrategyStylePanel";

export default function AnalyzeScreen() {
  const { backtest, runBacktest, risk, updateRisk } = useTrading();

  return (
    <div className="space-y-4">
      <StrategyStylePanel />
      <div className="tv-panel p-4">
        <div className="text-sm font-bold">Analyze</div>
        <div className="text-xs text-slate-400 mt-1">
          A TradingView-like workflow: tune risk, run a backtest, inspect equity curve and headline metrics.
        </div>
      </div>

      <div className="grid lg:grid-cols-2 gap-4">
        <RiskPanel risk={risk} onUpdate={updateRisk} />
        <BacktestPanel results={backtest} onRun={runBacktest} />
      </div>
    </div>
  );
}
