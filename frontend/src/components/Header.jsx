import React from "react";

export default function Header({ connected }) {
  const now = new Date().toLocaleString();
  return (
    <div className="rounded-2xl p-6 shadow-2xl border border-indigo-400/30 bg-gradient-to-r from-indigo-600/80 via-violet-600/80 to-fuchsia-600/80 backdrop-blur">
      <div className="flex items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-extrabold tracking-tight">AI Trading Bot Dashboard</h1>
          <p className="text-sm text-indigo-100 mt-1">Live simulation · Spring Boot + React presentation view</p>
        </div>
        <div className="text-right">
          <div className="text-sm opacity-90">{now}</div>
          <span className={`inline-flex items-center mt-2 px-3 py-1 rounded-full text-xs font-semibold ${connected ? "bg-emerald-500/90" : "bg-red-500/90"}`}>
            <span className="w-2 h-2 rounded-full bg-white mr-2" />
            {connected ? "CONNECTED" : "DISCONNECTED"}
          </span>
        </div>
      </div>
    </div>
  );
}
