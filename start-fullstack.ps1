param(
    [switch]$NoBrowser,
    # Run `npm install` every time. Default: skip if frontend\node_modules already exists (saves ~15-60s).
    [switch]$InstallNpm,
    # Start backend with `java -jar` instead of `mvn spring-boot:run` (faster after the JAR exists; builds JAR once if missing).
    [switch]$UseJar,
    # Max seconds to wait for port 3000 before opening the browser (slow Vite/PC may need the full window).
    [int]$DevServerWaitSeconds = 360,
    # Open the browser immediately without waiting for port 3000 (you may see 'can't be reached' until Vite is ready).
    [switch]$OpenBrowserEarly,
    # Serve frontend/dist with 'serve' (no Vite dev server). Requires: cd frontend; npm run build (once). Second window starts in seconds.
    [switch]$ServeBuild
)

$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $projectRoot

$backendDir = Join-Path $projectRoot "backend"
$frontendDir = Join-Path $projectRoot "frontend"
$portableNode = Join-Path $projectRoot "tools/node/node.exe"
$portableNpmCli = Join-Path $projectRoot "tools/node/node_modules/npm/bin/npm-cli.js"
$jarPath = Join-Path $backendDir "target\backend-0.0.1-SNAPSHOT.jar"

Write-Host "Starting AI Trading Bot Dashboard..." -ForegroundColor Cyan
Write-Host "Project root: $projectRoot" -ForegroundColor DarkGray
if (-not $InstallNpm -and (Test-Path (Join-Path $frontendDir "node_modules"))) {
    Write-Host "Tip: Skipping npm install (node_modules present). Use -InstallNpm after changing package.json." -ForegroundColor DarkGray
}
if ($UseJar) {
    Write-Host "Tip: -UseJar uses a pre-built Spring Boot JAR (faster JVM start than spring-boot:run)." -ForegroundColor DarkGray
}
if ($ServeBuild) {
    Write-Host "Tip: -ServeBuild skips Vite dev server; uses static files in frontend\dist (create with: npm run build)." -ForegroundColor DarkGray
}

$usePortableNpm = (Test-Path $portableNode) -and (Test-Path $portableNpmCli)
if (-not $usePortableNpm) {
    if (-not (Get-Command node -ErrorAction SilentlyContinue) -or -not (Get-Command npm.cmd -ErrorAction SilentlyContinue)) {
        Write-Host ""
        Write-Host "ERROR: Node.js not found." -ForegroundColor Red
        Write-Host "  Option A: Install Node LTS from https://nodejs.org (then reopen PowerShell)." -ForegroundColor Yellow
        Write-Host "  Option B: Restore portable Node: tools\node\node.exe + tools\node\node_modules\npm\..." -ForegroundColor Yellow
        exit 1
    }
    Write-Host "Using Node/npm from PATH (portable bundle incomplete or missing)." -ForegroundColor DarkGray
} else {
    Write-Host "Using portable Node: $portableNode" -ForegroundColor DarkGray
}

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Host "WARNING: java not on PATH. Backend may fail without JDK 17+. Install Temurin etc. and reopen PowerShell." -ForegroundColor Yellow
}

function Stop-ListenerOnPort([int]$port) {
    # netstat -ano parses in ~50ms on typical PCs. Get-NetTCPConnection -LocalPort is often 300–800ms+ per call on Windows.
    try {
        $seen = @{}
        foreach ($line in (netstat -ano)) {
            $t = @($line.Trim() -split '\s+' | Where-Object { $_ })
            if ($t.Length -lt 5 -or $t[0] -ne 'TCP') { continue }
            $local = $t[1]
            $foreign = $t[2]
            if ($foreign -ne '0.0.0.0:0' -and $foreign -ne '[::]:0') { continue }
            if ($local -notmatch ':([0-9]+)$') { continue }
            if ([int]$Matches[1] -ne $port) { continue }
            $pidVal = [int]$t[-1]
            if ($pidVal -le 0 -or $seen.ContainsKey($pidVal)) { continue }
            $seen[$pidVal] = $true
            Write-Host "Stopping process on port $port (PID $pidVal)..." -ForegroundColor Yellow
            Stop-Process -Id $pidVal -Force -ErrorAction SilentlyContinue
        }
    } catch {
        Write-Host "(Could not inspect port $port : $($_.Exception.Message))" -ForegroundColor DarkGray
    }
}
Stop-ListenerOnPort 8080
Stop-ListenerOnPort 3000

$mvnw = Join-Path $projectRoot "mvnw.cmd"
if (-not (Test-Path $mvnw)) {
    Write-Host "ERROR: mvnw.cmd not found at $mvnw" -ForegroundColor Red
    exit 1
}

# Run npm install before any server so Vite is not competing with Maven for disk/CPU during its first optimize step.
$nodeMods = Join-Path $frontendDir "node_modules"
$runNpmInstall = $InstallNpm -or -not (Test-Path $nodeMods)
if ($runNpmInstall) {
    Write-Host "Installing frontend dependencies (no time limit - on a slow PC or network this can take 10-60+ minutes)..." -ForegroundColor Yellow
    Write-Host "  Run once: cd frontend; npm install   then re-run this script to skip this step." -ForegroundColor DarkGray
    Push-Location $frontendDir
    try {
        if ($usePortableNpm) {
            & $portableNode $portableNpmCli "install"
        } else {
            npm install
        }
    } finally {
        Pop-Location
    }
} else {
    Write-Host "Skipping npm install." -ForegroundColor DarkGray
}

if ($UseJar) {
    if (-not (Test-Path $jarPath)) {
        Write-Host "Building backend JAR (needed for -UseJar; first Maven run can take many minutes while dependencies download)..." -ForegroundColor Yellow
        & $mvnw -f "backend/pom.xml" -q -DskipTests -T 1C package
        if (-not (Test-Path $jarPath)) {
            Write-Host "ERROR: JAR not found at $jarPath after build." -ForegroundColor Red
            exit 1
        }
    }
    # Force 8080 so a parent-shell PORT=3000 (common on hosting tutorials) does not steal the UI port from Vite.
    $backendCmd = "Set-Location -LiteralPath '$projectRoot'; `$env:PORT='8080'; `$env:SERVER_PORT='8080'; java -jar '$jarPath'"
} else {
    $backendCmd = "Set-Location -LiteralPath '$projectRoot'; `$env:PORT='8080'; `$env:SERVER_PORT='8080'; " + "`& '$mvnw' -f 'backend/pom.xml' -T 1C spring-boot:run"
}

if ($ServeBuild) {
    $buildIndex = Join-Path $frontendDir "dist\index.html"
    if (-not (Test-Path $buildIndex)) {
        Write-Host ""
        Write-Host "ERROR: -ServeBuild needs a production bundle at frontend\dist\" -ForegroundColor Red
        Write-Host "Run once from project root:" -ForegroundColor Yellow
        Write-Host '  cd frontend' -ForegroundColor White
        Write-Host '  $env:VITE_API_BASE_URL="http://localhost:8080/api"; $env:VITE_WS_BASE_URL="http://localhost:8080"; npm run build' -ForegroundColor White
        Write-Host '  cd ..' -ForegroundColor White
        Write-Host 'Then run: .\start-fullstack.ps1 -ServeBuild' -ForegroundColor White
        exit 1
    }
    Write-Host 'Starting frontend on port 3000 (static serve, new window) - no Vite dev server...' -ForegroundColor Green
    if ($usePortableNpm) {
        $npmStartLine = ('& "{0}" "{1}" run serve:build' -f $portableNode, $portableNpmCli)
    } else {
        $npmStartLine = "npm.cmd run serve:build"
    }
    $feScript = @(
        "Set-Location -LiteralPath `"$frontendDir`"",
        $npmStartLine
    ) -join "`n"
} else {
    Write-Host "Starting frontend on port 3000 (Vite dev server, new window)..." -ForegroundColor Green
    Write-Host '  Vite usually reaches ready in seconds. Use -ServeBuild after npm run build for an instant static window.' -ForegroundColor DarkGray
    if ($usePortableNpm) {
        $npmStartLine = ('& "{0}" "{1}" run dev' -f $portableNode, $portableNpmCli)
    } else {
        $npmStartLine = "npm.cmd run dev"
    }
    $feScript = @(
        "Set-Location -LiteralPath `"$frontendDir`"",
        "`$env:BROWSER='none'",
        "`$env:VITE_API_BASE_URL=''",
        "`$env:VITE_WS_BASE_URL=''",
        "`$env:VITE_OAUTH_ENABLED='true'",
        "`$env:VITE_OAUTH_CLIENT_ID='demo-client'",
        "`$env:VITE_OAUTH_CLIENT_SECRET='demo-secret'",
        "`$env:VITE_OAUTH_USERNAME='demo'",
        "`$env:VITE_OAUTH_PASSWORD='demo'",
        $npmStartLine
    ) -join "`n"
}

Write-Host "Tip: Frontend window starts first, then backend, so Vite is not competing with Maven for disk/CPU during its first dependency optimize." -ForegroundColor DarkGray
Start-Process powershell -ArgumentList @(
    "-NoProfile", "-ExecutionPolicy", "Bypass", "-NoExit", "-Command", $feScript
) -WorkingDirectory $frontendDir

if ($UseJar) {
    Write-Host "Starting backend on port 8080 (java -jar, new window)..." -ForegroundColor Green
} else {
    Write-Host "Starting backend on port 8080 (Maven spring-boot:run, new window)..." -ForegroundColor Green
}
Start-Process powershell -ArgumentList @(
    "-NoProfile", "-ExecutionPolicy", "Bypass", "-NoExit", "-Command", $backendCmd
) -WorkingDirectory $projectRoot

function Test-TcpPortOpen {
    param([string]$HostName, [int]$Port, [int]$TimeoutMs = 1500)
    $client = $null
    try {
        $client = New-Object System.Net.Sockets.TcpClient
        $connect = $client.BeginConnect($HostName, $Port, $null, $null)
        $waited = $connect.AsyncWaitHandle.WaitOne($TimeoutMs, $false)
        if (-not $waited) { return $false }
        $client.EndConnect($connect)
        return $client.Connected
    } catch {
        return $false
    } finally {
        if ($null -ne $client) { $client.Close() }
    }
}

function Wait-DevServerReady {
    param([int]$MaxSeconds = 360)
    $deadline = (Get-Date).AddSeconds($MaxSeconds)
    $started = Get-Date
    Write-Host "Waiting for TCP port 3000 (up to $MaxSeconds s). Tip: -OpenBrowserEarly skips this wait." -ForegroundColor DarkGray
    $nextMsg = 15
    while ((Get-Date) -lt $deadline) {
        if ((Test-TcpPortOpen -HostName '127.0.0.1' -Port 3000) -or (Test-TcpPortOpen -HostName '::1' -Port 3000)) {
            return $true
        }
        Start-Sleep -Seconds 2
        $elapsed = [int](((Get-Date) - $started).TotalSeconds)
        if ($elapsed -ge $nextMsg) {
            Write-Host "  ...still waiting for port 3000 (${elapsed}s / ${MaxSeconds}s)" -ForegroundColor DarkGray
            $nextMsg += 15
        }
    }
    return $false
}

Write-Host ""
Write-Host 'Launched servers - you should have TWO new blue PowerShell windows:' -ForegroundColor Cyan
if ($ServeBuild) {
    Write-Host '  [1] FRONTEND (static files) -> starts in seconds; look for: Local: http://localhost:3000' -ForegroundColor White
} else {
    Write-Host '  [1] FRONTEND (Vite dev) -> wait for: Local: http://localhost:3000' -ForegroundColor White
}
Write-Host '  [2] BACKEND  (Maven / Java)  -> wait for a line like: Started TradingBotApplication' -ForegroundColor White
Write-Host ""
Write-Host '  API:    http://localhost:8080' -ForegroundColor DarkGray
Write-Host '  App:    http://localhost:3000/#/' -ForegroundColor DarkGray
Write-Host ""
Write-Host 'Why it can feel slow: first Vite run may pre-bundle deps (see frontend\node_modules\.vite cache). Maven + Spring first boot is heavy on CPU/disk.' -ForegroundColor DarkGray
Write-Host 'Faster next time: omit -InstallNpm if node_modules exists; use -UseJar after one successful mvn package.' -ForegroundColor DarkGray

if (-not $NoBrowser) {
    $appUrl = 'http://localhost:3000/#/'
    if ($OpenBrowserEarly) {
        Write-Host ""
        Write-Host 'Opening browser now (Vite may not be ready yet - refresh with F5 if you see an error).' -ForegroundColor Yellow
        Start-Process $appUrl
        Write-Host 'Tip: omit -OpenBrowserEarly to wait until port 3000 is open (max ' -NoNewline -ForegroundColor DarkGray
        Write-Host $DevServerWaitSeconds -NoNewline -ForegroundColor DarkGray
        Write-Host ' s).' -ForegroundColor DarkGray
    } else {
        Write-Host ""
        Write-Host 'Waiting until port 3000 is open, then opening the browser...' -ForegroundColor Cyan
        if (Wait-DevServerReady -MaxSeconds $DevServerWaitSeconds) {
            Start-Process $appUrl
            Write-Host 'Opened the app in your browser.' -ForegroundColor Green
        } else {
            Write-Host "Port 3000 did not open within ${DevServerWaitSeconds}s - open the app manually when the FRONTEND window is ready:" -ForegroundColor Yellow
            Write-Host "  $appUrl" -ForegroundColor White
            Write-Host 'Tip: increase wait: -DevServerWaitSeconds 600   or open early: -OpenBrowserEarly' -ForegroundColor DarkGray
        }
    }
} else {
    Write-Host 'Skipped browser (-NoBrowser). When ready open http://localhost:3000/#/' -ForegroundColor DarkGray
}
Write-Host 'Tip: Vite sets BROWSER=none so you only get this one tab from the script.' -ForegroundColor DarkGray
