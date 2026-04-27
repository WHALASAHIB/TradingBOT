import React from "react";

export default class ErrorBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { error: null };
  }

  static getDerivedStateFromError(error) {
    return { error };
  }

  componentDidCatch(error, info) {
    console.error(error, info);
  }

  render() {
    if (this.state.error) {
      return (
        <div className="min-h-screen bg-[#0b0e11] text-rose-200 p-6 font-mono text-sm">
          <h1 className="text-xl font-bold text-white mb-2">Dashboard failed to render</h1>
          <p className="text-slate-400 mb-4">
            Open the browser devtools console (F12) for the stack trace. Common causes: backend not running on
            port 8080, blocked WebSocket, or a bad API response shape.
          </p>
          <pre className="rounded-xl border border-slate-800 bg-black/40 p-4 overflow-auto text-xs text-rose-100">
            {String(this.state.error)}
          </pre>
        </div>
      );
    }
    return this.props.children;
  }
}
