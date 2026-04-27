import React from "react";
import { ChartToolsProvider } from "../../context/ChartToolsContext";
import TvTopBar from "./TvTopBar";
import TvLeftRail from "./TvLeftRail";
import TvWatchlist from "./TvWatchlist";
import TvIdeasPanel from "./TvIdeasPanel";

export default function TvWorkspace({ children }) {
  return (
    <ChartToolsProvider>
      <div className="min-h-screen tv-bg text-slate-100">
        <TvTopBar />

        <div className="max-w-[1600px] mx-auto">
          <div className="flex">
            <TvLeftRail />

            <div className="flex-1 min-w-0 p-3">{children}</div>

            <div className="hidden xl:block w-[320px] shrink-0 p-3 space-y-3 border-l border-slate-800/80 bg-[#0b0e11]/40">
              <TvWatchlist />
              <TvIdeasPanel />
            </div>
          </div>

          <div className="xl:hidden px-3 pb-4 grid md:grid-cols-2 gap-3">
            <TvWatchlist />
            <TvIdeasPanel />
          </div>
        </div>
      </div>
    </ChartToolsProvider>
  );
}
