import React, { useEffect, useMemo, useState } from "react";
import { NavLink, useNavigate } from "react-router-dom";
import toast from "react-hot-toast";
import api from "../api/axiosConfig";
import { useTrading } from "../context/TradingContext";

const NAV = [
  { label: "Home", to: "/finviz", end: true },
  { label: "News", to: "/community", end: false },
  { label: "Screener", to: "/analyze", end: false },
  { label: "Charts", to: "/chart", end: false },
  { label: "Trade", to: "/trade", end: false },
  { label: "Maps", to: "/community" },
  { label: "Groups", to: "/community" },
  { label: "Portfolio", to: "/trade" },
  { label: "Insider", to: "/analyze" },
  { label: "Futures", to: "/finviz" },
  { label: "Forex", to: "/finviz" },
  { label: "Crypto", to: "/chart" },
  { label: "Calendar", to: "/analyze" }
];

const HEADLINES = [
  { time: "1:36 PM", title: "US stocks trade lower as macro headlines drive sector rotation (simulated).", href: "#" },
  { time: "12:50 PM", title: "Volatility edges up ahead of data week; breadth weakens under the surface.", href: "#" },
  { time: "11:20 AM", title: "Mega-cap tech mixed; semis outperform in demo tape.", href: "#" }
];

const MAJOR = [
  { t: "AAPL", ch: -0.42 },
  { t: "MSFT", ch: 0.18 },
  { t: "NVDA", ch: 1.92 },
  { t: "AMZN", ch: -0.31 },
  { t: "GOOGL", ch: 0.05 },
  { t: "META", ch: 0.74 },
  { t: "TSLA", ch: -1.15 },
  { t: "JPM", ch: -0.22 }
];

const CAL_ROWS = [
  { time: "8:30 AM", name: "Retail Sales MoM", impact: "high", act: "0.7%", exp: "0.5%", prior: "0.4%" },
  { time: "10:00 AM", name: "Business Inventories", impact: "med", act: "0.2%", exp: "0.2%", prior: "0.1%" },
  { time: "2:00 PM", name: "Fed speaker (demo)", impact: "low", act: "—", exp: "—", prior: "—" }
];

const EARNINGS = [
  { day: "Today (b)", tickers: ["UNH", "GE", "RTX", "DHR", "MMM"] },
  { day: "Today (a)", tickers: ["ISRG", "CB", "COF", "UAL", "WRB"] },
  { day: "Tomorrow", tickers: ["TSLA", "LRCX", "IBM", "TXN", "BA"] }
];

const FUTURES = [
  { n: "Crude Oil", v: "78.42", ch: "+0.62", pct: "+0.80%" },
  { n: "S&P 500", v: "5,842.00", ch: "-12.50", pct: "-0.21%" },
  { n: "Nasdaq 100", v: "20,910.25", ch: "-48.00", pct: "-0.23%" },
  { n: "Gold", v: "2,685.10", ch: "+4.20", pct: "+0.16%" }
];

const FX = [
  { pair: "EUR/USD", v: "1.0840", ch: "-0.0012", pct: "-0.11%" },
  { pair: "USD/JPY", v: "151.20", ch: "+0.08", pct: "+0.05%" },
  { pair: "GBP/USD", v: "1.2650", ch: "+0.0004", pct: "+0.03%" }
];

function finLinkClass({ isActive }) {
  return `px-2 py-1 rounded whitespace-nowrap ${isActive ? "bg-black/25 text-white" : "text-[#dce8ec] hover:text-white hover:bg-black/15"}`;
}

export default function FinvizScreen() {
  const navigate = useNavigate();
  const { setSymbol } = useTrading();
  const [tape, setTape] = useState(null);

  useEffect(() => {
    let cancelled = false;
    const load = async () => {
      try {
        const { data } = await api.get("/market/dashboard-tape");
        if (!cancelled) {
          setTape(data);
        }
      } catch {
        if (!cancelled) {
          setTape(null);
        }
      }
    };
    load();
    const id = setInterval(load, 4000);
    return () => {
      cancelled = true;
      clearInterval(id);
    };
  }, []);

  const gainers = useMemo(() => {
    const rows = tape?.gainers || [];
    return rows.map((r) => ({
      t: r.symbol,
      last: Number(r.last) || 0,
      ch: Number(r.changePercent) || 0,
      vol: String(r.volume ?? "—"),
      tag: "Tape"
    }));
  }, [tape]);

  const losers = useMemo(() => {
    const rows = tape?.losers || [];
    return rows.map((r) => ({
      t: r.symbol,
      last: Number(r.last) || 0,
      ch: Number(r.changePercent) || 0,
      vol: String(r.volume ?? "—"),
      tag: "Tape"
    }));
  }, [tape]);

  const breadthTiles = useMemo(() => {
    const adv = tape?.advancingPct ?? 50;
    const dec = tape?.decliningPct ?? 50;
    return [
      ["Advancing", `${adv.toFixed(1)}%`],
      ["Declining", `${dec.toFixed(1)}%`],
      ["Focus symbol", "from Watch / Chart"],
      ["Tape source", "subscribed symbols"],
      ["Above SMA50", "n/a (demo)"],
      ["Below SMA50", "n/a (demo)"],
      ["Above SMA200", "n/a (demo)"],
      ["Below SMA200", "n/a (demo)"]
    ];
  }, [tape]);

  const pickSymbol = (t) => {
    setSymbol(t);
    navigate("/chart");
    toast.success(`Opened ${t} on Chart`);
  };

  return (
    <div className="rounded-xl overflow-hidden border border-[#2a4a58] shadow-lg text-[11px] leading-tight font-sans">
      <div className="bg-[#29434e] text-[#b8d0d8] px-2 py-1 flex flex-wrap items-center gap-x-1 gap-y-0.5 border-b border-black/20">
        <span className="text-white font-bold mr-2">Finviz‑style</span>
        {NAV.map((item) => (
          <NavLink key={item.label} to={item.to} className={finLinkClass} end={Boolean(item.end)}>
            {item.label}
          </NavLink>
        ))}
        <span className="ml-auto text-[10px] opacity-80 hidden sm:inline">Quotes delayed · simulated dashboard</span>
      </div>

      <div className="bg-[#d3dee2] text-[#1a2b33] px-2 py-1 border-b border-[#9fb4bc]">
        <span className="font-semibold">{new Date().toLocaleString(undefined, { weekday: "short", hour: "numeric", minute: "2-digit" })}</span>
        <span className="mx-1">—</span>
        <span>
          Tape is <span className="font-bold">simulated</span> for presentation. Layout inspired by{" "}
          <a className="text-[#0b5fff] underline" href="https://finviz.com/" target="_blank" rel="noreferrer">
            finviz.com
          </a>
          .
        </span>
      </div>

      <div className="bg-[#eceff1] px-1 py-1 space-y-1">
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-1">
          {breadthTiles.map(([a, b]) => (
            <div key={a} className="bg-white border border-[#b9c9ce] px-2 py-1">
              <div className="text-[10px] text-[#5a6e76]">{a}</div>
              <div className="font-bold text-[#1a2b33]">{b}</div>
            </div>
          ))}
        </div>

        <div className="grid grid-cols-1 xl:grid-cols-12 gap-1">
          <div className="xl:col-span-5 grid grid-cols-1 md:grid-cols-2 gap-1">
            <TickerTable title="Tape · Gainers (subscribed)" rows={gainers.length ? gainers : [{ t: "—", last: 0, ch: 0, vol: "—", tag: "Add symbols" }]} onPick={pickSymbol} up />
            <TickerTable title="Tape · Losers (subscribed)" rows={losers.length ? losers : [{ t: "—", last: 0, ch: 0, vol: "—", tag: "Add symbols" }]} onPick={pickSymbol} up={false} />
          </div>

          <div className="xl:col-span-4 space-y-1">
            <div className="bg-white border border-[#b9c9ce]">
              <div className="bg-[#385d70] text-white font-bold px-2 py-1 text-[10px]">Headlines</div>
              <ul className="p-1 space-y-1 max-h-48 overflow-y-auto scrollbar-thin">
                {HEADLINES.map((h) => (
                  <li key={h.title} className="border-b border-[#e2e8ec] last:border-0 pb-1">
                    <span className="text-[#5a6e76]">{h.time}</span>{" "}
                    <button type="button" className="text-[#0b5fff] hover:underline text-left" onClick={() => navigate("/analyze")}>
                      {h.title}
                    </button>
                  </li>
                ))}
              </ul>
            </div>
            <div className="bg-white border border-[#b9c9ce] p-1">
              <div className="font-bold text-[#385d70] mb-1">Major news (demo tickers)</div>
              <div className="flex flex-wrap gap-x-2 gap-y-0.5">
                {MAJOR.map((m) => (
                  <button
                    key={m.t}
                    type="button"
                    className="text-[#0b5fff] hover:underline font-semibold"
                    onClick={() => pickSymbol(m.t)}
                  >
                    {m.t}
                  </button>
                ))}
                <span className="text-[#5a6e76]">· click symbol → Chart</span>
              </div>
            </div>
          </div>

          <div className="xl:col-span-3 space-y-1">
            <div className="bg-white border border-[#b9c9ce]">
              <div className="bg-[#385d70] text-white font-bold px-2 py-1 text-[10px]">Calendar · Economic (demo)</div>
              <table className="w-full text-left">
                <thead>
                  <tr className="bg-[#e8eef0] text-[10px] text-[#5a6e76]">
                    <th className="p-1 border border-[#b9c9ce]">Time</th>
                    <th className="p-1 border border-[#b9c9ce]">Event</th>
                    <th className="p-1 border border-[#b9c9ce]">Act.</th>
                    <th className="p-1 border border-[#b9c9ce]">Exp.</th>
                  </tr>
                </thead>
                <tbody>
                  {CAL_ROWS.map((r) => (
                    <tr key={r.name}>
                      <td className="p-1 border border-[#b9c9ce] whitespace-nowrap">{r.time}</td>
                      <td className="p-1 border border-[#b9c9ce]">{r.name}</td>
                      <td className="p-1 border border-[#b9c9ce]">{r.act}</td>
                      <td className="p-1 border border-[#b9c9ce]">{r.exp}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="bg-white border border-[#b9c9ce]">
              <div className="bg-[#385d70] text-white font-bold px-2 py-1 text-[10px]">Earnings (demo)</div>
              <div className="p-1 space-y-1">
                {EARNINGS.map((e) => (
                  <div key={e.day}>
                    <div className="text-[10px] font-bold text-[#5a6e76]">{e.day}</div>
                    <div className="flex flex-wrap gap-1">
                      {e.tickers.map((t) => (
                        <button key={t} type="button" className="text-[#0b5fff] font-semibold hover:underline" onClick={() => pickSymbol(t)}>
                          {t}
                        </button>
                      ))}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-1">
          <MiniTable title="Futures (static)" rows={FUTURES} />
          <MiniTable title="Forex (static)" rows={FX} pairs />
        </div>

        <div className="text-center text-[10px] text-[#5a6e76] py-1 bg-[#dfe7ea] border border-[#b9c9ce] rounded">
          Finviz is a trademark of its owner. This screen is an original UI homage for your local demo only.
        </div>
      </div>
    </div>
  );
}

function TickerTable({ title, rows, onPick, up }) {
  return (
    <div className="bg-white border border-[#b9c9ce]">
      <div className="bg-[#385d70] text-white font-bold px-2 py-1 flex justify-between items-center text-[10px]">
        <span>{title}</span>
        <span className="opacity-80">Ticker · Last · Chg · Vol</span>
      </div>
      <table className="w-full">
        <tbody>
          {rows.map((r, idx) => (
            <tr key={`${r.t}-${idx}`} className="hover:bg-[#f0f7f9]">
              <td className="p-0.5 border-b border-[#e2e8ec] w-[22%]">
                <button
                  type="button"
                  disabled={r.t === "—"}
                  className="text-[#0b5fff] font-bold hover:underline disabled:opacity-40"
                  onClick={() => r.t !== "—" && onPick(r.t)}
                >
                  {r.t}
                </button>
              </td>
              <td className="p-0.5 border-b border-[#e2e8ec] text-right w-[22%]">{r.last.toFixed(2)}</td>
              <td className={`p-0.5 border-b border-[#e2e8ec] text-right font-semibold w-[20%] ${up ? "text-[#008800]" : "text-[#cc0000]"}`}>
                {r.ch >= 0 ? "+" : ""}
                {r.ch.toFixed(2)}%
              </td>
              <td className="p-0.5 border-b border-[#e2e8ec] text-right text-[#5a6e76] w-[18%]">{r.vol}</td>
              <td className="p-0.5 border-b border-[#e2e8ec] text-[10px] text-[#0b5fff] w-[18%]">{r.tag}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function MiniTable({ title, rows, pairs }) {
  return (
    <div className="bg-white border border-[#b9c9ce]">
      <div className="bg-[#385d70] text-white font-bold px-2 py-1 text-[10px]">{title}</div>
      <table className="w-full">
        <thead>
          <tr className="bg-[#e8eef0] text-[10px] text-[#5a6e76]">
            <th className="p-1 border border-[#b9c9ce] text-left">{pairs ? "Pair" : "Contract"}</th>
            <th className="p-1 border border-[#b9c9ce]">Last</th>
            <th className="p-1 border border-[#b9c9ce]">Chg</th>
            <th className="p-1 border border-[#b9c9ce]">Chg %</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={pairs ? r.pair : r.n}>
              <td className="p-1 border border-[#b9c9ce] font-semibold text-[#0b5fff]">{pairs ? r.pair : r.n}</td>
              <td className="p-1 border border-[#b9c9ce] text-right">{r.v}</td>
              <td className={`p-1 border border-[#b9c9ce] text-right ${String(r.ch).startsWith("-") ? "text-[#cc0000]" : "text-[#008800]"}`}>{r.ch}</td>
              <td className={`p-1 border border-[#b9c9ce] text-right ${String(r.pct).startsWith("-") ? "text-[#cc0000]" : "text-[#008800]"}`}>{r.pct}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
