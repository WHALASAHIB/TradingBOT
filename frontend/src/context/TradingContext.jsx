import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import toast from "react-hot-toast";
import SockJS from "sockjs-client";
import { Client } from "@stomp/stompjs";
import api from "../api/axiosConfig";
import { bootstrapOAuth } from "../auth/oauth";
import { getWsOrigin } from "../config/env";
import { apiErrorMessage } from "../util/apiError";

const TradingContext = createContext(null);

export function TradingProvider({ children }) {
  const [symbol, setSymbol] = useState("AAPL");
  const [market, setMarket] = useState({});
  const [signal, setSignal] = useState({ action: "HOLD" });
  const [ohlc, setOhlc] = useState([]);
  const [interval, setChartInterval] = useState("1D");
  const [orders, setOrders] = useState([]);
  const [positions, setPositions] = useState([]);
  const [backtest, setBacktest] = useState({});
  const [risk, setRisk] = useState({});
  const [portfolio, setPortfolio] = useState({});
  const [tradingStyle, setTradingStyleState] = useState({});
  const [autoActive, setAutoActive] = useState(true);
  const [autoTrade, setAutoTrade] = useState({});
  const [apiConnected, setApiConnected] = useState(true);
  const [wsConnected, setWsConnected] = useState(false);

  const applyAutoTradePayload = useCallback((payload) => {
    if (!payload || typeof payload !== "object") {
      return;
    }
    if ("active" in payload) {
      setAutoActive(Boolean(payload.active));
    }
    setAutoTrade({
      equityStopAnchor: payload.equityStopAnchor ?? null,
      profitStopUsd: payload.profitStopUsd ?? null,
      lossStopUsd: payload.lossStopUsd ?? null,
      plVsAnchorUsd: payload.plVsAnchorUsd ?? null,
      equityStopMessage: payload.equityStopMessage ?? null
    });
  }, []);

  const loadAll = useCallback(async () => {
    try {
      const [s, h, o, p, b, r, a, port, sty] = await Promise.all([
        api.get(`/signal/latest?symbol=${encodeURIComponent(symbol)}&interval=${encodeURIComponent(interval)}`),
        api.get(`/market/ohlc?symbol=${encodeURIComponent(symbol)}&interval=${encodeURIComponent(interval)}`),
        api.get("/orders"),
        api.get("/positions"),
        api.get("/backtest/results"),
        api.get("/risk/status"),
        api.get("/autotrade/status"),
        api.get("/portfolio/summary"),
        api.get("/trading-style")
      ]);
      setSignal(s?.data && typeof s.data === "object" && !Array.isArray(s.data) ? s.data : { action: "HOLD" });
      setOhlc(Array.isArray(h?.data) ? h.data : []);
      setOrders(Array.isArray(o?.data) ? o.data : []);
      setPositions(Array.isArray(p?.data) ? p.data : []);
      setBacktest(b?.data && typeof b.data === "object" && !Array.isArray(b.data) ? b.data : {});
      setRisk(r?.data && typeof r.data === "object" && !Array.isArray(r.data) ? r.data : {});
      applyAutoTradePayload(a?.data);
      setPortfolio(port?.data && typeof port.data === "object" ? port.data : {});
      setTradingStyleState(sty?.data && typeof sty.data === "object" ? sty.data : {});
      setApiConnected(true);
    } catch (e) {
      setApiConnected(false);
      const hint =
        import.meta.env.DEV && typeof window !== "undefined"
          ? " Start the backend (port 8080) or run .\\start-fullstack.ps1."
          : "";
      toast.error(`${apiErrorMessage(e, "Backend connection failed")}.${hint}`);
    }
  }, [symbol, interval, applyAutoTradePayload]);

  const setTradingStyle = useCallback(async (style) => {
    const { data } = await api.post("/trading-style", { style: String(style).toUpperCase() });
    setTradingStyleState(data && typeof data === "object" ? data : {});
    await loadAll();
    return data;
  }, [loadAll]);

  const applyCustomStrategy = useCallback(async (strategyId) => {
    const { data } = await api.post("/trading-style", {
      style: "CUSTOM",
      strategyId: String(strategyId)
    });
    setTradingStyleState(data && typeof data === "object" ? data : {});
    await loadAll();
    return data;
  }, [loadAll]);

  useEffect(() => {
    (async () => {
      try {
        await bootstrapOAuth();
      } catch {
        // optional
      }
      await loadAll();
    })();
    const id = setInterval(loadAll, 3000);
    return () => clearInterval(id);
  }, [loadAll]);

  useEffect(() => {
    (async () => {
      try {
        await api.post("/market/subscribe", { symbol, interval });
      } catch {
        // ignore subscribe failures in UI prototype
      }
    })();
  }, [symbol, interval]);

  useEffect(() => {
    const wsBase = getWsOrigin();
    const sockUrl = `${wsBase}/ws`;

    const client = new Client({
      webSocketFactory: () => new SockJS(sockUrl),
      reconnectDelay: 2000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      debug: () => {}
    });

    let subscription = null;

    client.onConnect = () => {
      setWsConnected(true);
      subscription = client.subscribe(`/topic/market.${symbol}`, (message) => {
        try {
          const payload = JSON.parse(message.body);
          const { portfolio: pf, ...quote } = payload;
          setMarket(quote);
          if (pf && typeof pf === "object") {
            setPortfolio(pf);
          }
        } catch {
          // ignore
        }
      });
    };

    client.onStompError = () => setWsConnected(false);
    client.onWebSocketClose = () => setWsConnected(false);

    try {
      client.activate();
    } catch {
      setWsConnected(false);
    }

    return () => {
      try {
        if (subscription) {
          subscription.unsubscribe();
        }
      } catch {
        // ignore
      }
      try {
        client.deactivate();
      } catch {
        // ignore
      }
    };
  }, [symbol]);

  const placeTrade = useCallback(
    async (side, quantity) => {
      try {
        await api.post(`/trade/${side}`, { symbol, quantity, urgent: true });
        toast.success(`${String(side).toUpperCase()} filled (simulated)`);
        void loadAll();
      } catch (e) {
        toast.error(apiErrorMessage(e, "Trade failed"));
      }
    },
    [symbol, loadAll]
  );

  const closePosition = useCallback(
    async (sym) => {
      const s = (sym || symbol).toUpperCase();
      try {
        await api.post("/trade/close", { symbol: s });
        toast.success(`Closed position in ${s} — balance updated`);
        void loadAll();
      } catch (e) {
        toast.error(apiErrorMessage(e, "Close failed"));
      }
    },
    [symbol, loadAll]
  );

  const runBacktest = useCallback(async () => {
    const r = await api.get("/backtest/run");
    setBacktest(r.data);
    toast.success("Backtest complete");
  }, []);

  const updateRisk = useCallback(async (params) => {
    await api.post("/risk/config", params);
    const r = await api.get("/risk/status");
    setRisk(r.data);
    await loadAll();
  }, [loadAll]);

  const toggleAuto = useCallback(async () => {
    const next = !autoActive;
    const { data } = await api.post("/autotrade/toggle", { active: next });
    applyAutoTradePayload(data);
    await loadAll();
  }, [autoActive, loadAll, applyAutoTradePayload]);

  const saveEquityStops = useCallback(
    async (profitStopUsd, lossStopUsd) => {
      const toNumOrNull = (v) => {
        if (v === "" || v === null || v === undefined) {
          return null;
        }
        const n = Number(v);
        return Number.isFinite(n) ? n : null;
      };
      const { data } = await api.post("/autotrade/equity-stops", {
        profitStopUsd: toNumOrNull(profitStopUsd),
        lossStopUsd: toNumOrNull(lossStopUsd)
      });
      applyAutoTradePayload(data);
      await loadAll();
      return data;
    },
    [applyAutoTradePayload, loadAll]
  );

  const clearEquityStops = useCallback(async () => {
    const { data } = await api.post("/autotrade/equity-stops", { clear: true });
    applyAutoTradePayload(data);
    await loadAll();
    return data;
  }, [applyAutoTradePayload, loadAll]);

  const value = useMemo(
    () => ({
      symbol,
      setSymbol,
      interval,
      setChartInterval,
      market,
      signal,
      ohlc,
      orders,
      positions,
      backtest,
      risk,
      portfolio,
      tradingStyle,
      setTradingStyle,
      applyCustomStrategy,
      autoActive,
      autoTrade,
      apiConnected,
      wsConnected,
      loadAll,
      placeTrade,
      closePosition,
      runBacktest,
      updateRisk,
      toggleAuto,
      saveEquityStops,
      clearEquityStops
    }),
    [
      symbol,
      interval,
      setChartInterval,
      market,
      signal,
      ohlc,
      orders,
      positions,
      backtest,
      risk,
      portfolio,
      tradingStyle,
      setTradingStyle,
      applyCustomStrategy,
      autoActive,
      autoTrade,
      apiConnected,
      wsConnected,
      loadAll,
      placeTrade,
      closePosition,
      runBacktest,
      updateRisk,
      toggleAuto,
      saveEquityStops,
      clearEquityStops
    ]
  );

  return <TradingContext.Provider value={value}>{children}</TradingContext.Provider>;
}

export function useTrading() {
  const ctx = useContext(TradingContext);
  if (!ctx) {
    throw new Error("useTrading must be used within TradingProvider");
  }
  return ctx;
}
