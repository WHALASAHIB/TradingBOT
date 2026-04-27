# Trading Bot Dashboard (simulator)

Full-stack demo: Spring Boot API + React UI (hash routes), H2 in-memory DB, simulated market and orders.

## Stack

| Part | Tech | Port |
|------|------|------|
| Backend | Spring Boot (`backend/`) | **8080** |
| Frontend | React, Tailwind, Recharts (`frontend/`) | **3000** |

## Run (Windows PowerShell)

From the folder that contains `start-fullstack.ps1`:

```powershell
cd "C:\Users\ilove\Desktop\TradingBot0.1"
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass -Force
.\start-fullstack.ps1
```

Two new PowerShell windows open (Maven + `npm run dev` / Vite). The script **waits until the dev server answers** before opening the browser (avoids a blank error page). If Node is missing, install deps in `frontend` or restore portable Node under `tools\node\` (see script messages).

**Useful flags:** `-NoBrowser` (no tab), `-OpenBrowserEarly` (tab before compile), `-ServeBuild` (needs `npm run build` first — fast second window), `-UseJar` (needs `mvn package` first — faster backend), `-InstallNpm` (force `npm install`).

## URLs (always use `/#/`)

| Screen | URL |
|--------|-----|
| Home | http://localhost:3000/#/ |
| Chart | http://localhost:3000/#/chart |
| Trade | http://localhost:3000/#/trade |
| Analyze | http://localhost:3000/#/analyze |
| Community | http://localhost:3000/#/community |
| Finviz-style | http://localhost:3000/#/finviz |
| Strategies | http://localhost:3000/#/strategies |

**Checks:** API `http://localhost:8080/api/risk/status` · SockJS `http://localhost:8080/ws/info` · H2 console `http://localhost:8080/h2-console`

## Manual start (without the script)

Backend:

```powershell
.\mvnw.cmd -f backend\pom.xml spring-boot:run
```

Frontend (from `frontend/`). Dev defaults use Vite’s proxy (`/api` and `/ws` to `localhost:8080`). Override with `VITE_*` in `.env.local` if needed:

```powershell
cd frontend
npm install
npm run dev
```

## Config

- Backend: `backend/src/main/resources/application.properties` (`PORT` / `SERVER_PORT`, risk, OAuth sim, `security.require-bearer`).
- Frontend env template: `frontend/.env.example`.

REST surface is under `/api/*` (controllers in `backend/src/main/java/com/tradingbot/`). Demo OAuth: `POST /api/oauth/token` (JSON body — see `oauth.js` / properties for fields).
