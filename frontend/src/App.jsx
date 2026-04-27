import React from "react";
import { Toaster } from "react-hot-toast";
import { HashRouter, Route, Routes } from "react-router-dom";
import { TradingProvider } from "./context/TradingContext";
import TvWorkspace from "./components/tv/TvWorkspace";

import HomeScreen from "./screens/HomeScreen";
import ChartScreen from "./screens/ChartScreen";
import TradeScreen from "./screens/TradeScreen";
import AnalyzeScreen from "./screens/AnalyzeScreen";
import CommunityScreen from "./screens/CommunityScreen";
import FinvizScreen from "./screens/FinvizScreen";
import StrategiesBrowseScreen from "./screens/StrategiesBrowseScreen";
import StrategyDetailScreen from "./screens/StrategyDetailScreen";
export default function App() {
  return (
    <HashRouter>
      <TradingProvider>
        <Toaster toastOptions={{ style: { background: "#0b0e11", color: "#f8fafc", border: "1px solid #1f2937" } }} />
        <TvWorkspace>
          <Routes>
            <Route path="/" element={<HomeScreen />} />
            <Route path="/chart" element={<ChartScreen />} />
            <Route path="/trade" element={<TradeScreen />} />
            <Route path="/analyze" element={<AnalyzeScreen />} />
            <Route path="/community" element={<CommunityScreen />} />
            <Route path="/finviz" element={<FinvizScreen />} />
            <Route path="/strategies" element={<StrategiesBrowseScreen />} />
            <Route path="/strategies/:id" element={<StrategyDetailScreen />} />
            <Route path="*" element={<HomeScreen />} />
          </Routes>
        </TvWorkspace>
      </TradingProvider>
    </HashRouter>
  );
}
