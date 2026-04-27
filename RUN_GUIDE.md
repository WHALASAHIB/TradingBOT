# How to run the Trading Bot Dashboard (Windows)

Send this file with the **whole project folder** (zip is fine). Your friend should follow the steps below on **Windows** using **PowerShell**.

---

## 1. What to install first

| Requirement | Why |
|-------------|-----|
| **JDK 17 or newer** (`java` works in a new PowerShell window) | Spring Boot backend |
| **Node.js LTS** (includes `npm`) **or** a complete `tools\node\` folder in the project | Frontend / Vite |

**Internet:** The first run usually downloads Maven dependencies and may run `npm install` if `frontend\node_modules` is missing. That can take several minutes.

**Ports:** The app expects **3000** (website) and **8080** (API). Close other apps using those ports, or the startup script will try to stop whatever is listening there.

---

## 2. Where to run commands

1. Unzip / copy the project somewhere, e.g. `C:\Users\You\Desktop\TradingBot0.2`.
2. Open **PowerShell** (not necessarily “Run as administrator”).
3. Go to the folder that contains **`start-fullstack.ps1`**:

```powershell
cd "C:\Users\You\Desktop\TradingBot0.2"
```

(Change the path to match **their** folder.)

---

## 3. One-command start (recommended)

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass -Force
.\start-fullstack.ps1
```

**What should happen**

- **Two new blue PowerShell windows** open:
  - **Frontend** (Vite) — look for a line like `Local: http://localhost:3000/`
  - **Backend** (Java / Maven) — look for a line like `Started TradingBotApplication`
- The script may **wait up to several minutes**, then open a **browser** tab to the app.

**Main app URL (bookmark this):**  
[http://localhost:3000/#/](http://localhost:3000/#/)

Always use **`/#/`** in the URL (hash routing).

---

## 4. If something goes wrong

| Problem | What to try |
|---------|-------------|
| **“cannot be loaded because running scripts is disabled”** | Run the `Set-ExecutionPolicy -Scope Process ...` line above, then run `.\start-fullstack.ps1` again. |
| **Browser opens but page errors / blank** | Wait until the **frontend** window shows Vite ready, then press **F5**. Or run: `.\start-fullstack.ps1 -OpenBrowserEarly` and refresh when ready. |
| **“Port 3000 did not open”** | Let the frontend window finish; open [http://localhost:3000/#/](http://localhost:3000/#/) manually. On a slow PC, run: `.\start-fullstack.ps1 -DevServerWaitSeconds 600` |
| **Node / npm errors** | Install [Node.js LTS](https://nodejs.org), reopen PowerShell, or run: `.\start-fullstack.ps1 -InstallNpm` |
| **`java` not recognized** | Install a JDK 17+ (e.g. Temurin), reopen PowerShell, confirm `java -version` works. |

**Optional script flags**

- `.\start-fullstack.ps1 -NoBrowser` — do not open a browser tab automatically.
- `.\start-fullstack.ps1 -OpenBrowserEarly` — open the tab immediately (refresh if needed).

---

## 5. Quick health checks (optional)

After the backend window shows the app has started:

- API: [http://localhost:8080/api/risk/status](http://localhost:8080/api/risk/status)

---

## 6. Manual start (if they prefer not to use the script)

**Terminal 1 — backend** (from the project root, same folder as `mvnw.cmd`):

```powershell
.\mvnw.cmd -f backend\pom.xml spring-boot:run
```

**Terminal 2 — frontend:**

```powershell
cd frontend
npm install
npm run dev
```

Then open [http://localhost:3000/#/](http://localhost:3000/#/) in the browser.

---

## 7. More detail

See **`README.md`** in the same folder for stack overview, all screen URLs, and configuration notes.
