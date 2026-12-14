# =============================================================================
# 一键启动脚本（zlf / WEFW-XYES）
# 用法：powershell -ExecutionPolicy Bypass -File .\scripts\start-all.ps1
#       仅重启不重新构建：powershell -ExecutionPolicy Bypass -File .\scripts\start-all.ps1 -SkipBuild
# 说明：
#   1) 如已有本项目服务在运行，先自动停止旧进程
#      （否则 jar 被占用，mvn clean 会报 Failed to delete ...jar，新进程也会端口冲突）
#   2) 未传 -SkipBuild 时执行 mvn -B -DskipTests clean package
#   3) Nacos 未启动时自动调用 scripts\start-nacos.ps1
#   4) 依次启动 4 个服务（user 8081 / product 8082 / order 8083 / gateway 8080），等待端口就绪
# =============================================================================
param(
    [string]$JavaHome = "E:\jdk-17.0.16",
    [switch]$SkipBuild
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$env:JAVA_HOME = $JavaHome

$javaExe = Join-Path $JavaHome "bin\java.exe"
if (-not (Test-Path $javaExe)) {
    Write-Host "[ZLF] 未找到 JDK：$JavaHome" -ForegroundColor Red
    exit 1
}

$services = @(
    @{ Name = "user-service-zlf";    Port = 8081; Jar = "user-service-zlf\target\user-service-zlf-1.0.0.jar" },
    @{ Name = "product-service-zlf"; Port = 8082; Jar = "product-service-zlf\target\product-service-zlf-1.0.0.jar" },
    @{ Name = "order-service-zlf";   Port = 8083; Jar = "order-service-zlf\target\order-service-zlf-1.0.0.jar" },
    @{ Name = "gateway-service-zlf"; Port = 8080; Jar = "gateway-service-zlf\target\gateway-service-zlf-1.0.0.jar" }
)
$serviceNames = @("user-service-zlf", "product-service-zlf", "order-service-zlf", "gateway-service-zlf")

function Get-RunningServices {
    Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" | Where-Object {
        $line = $_.CommandLine
        $line -and ($serviceNames | Where-Object { $line -like "*$_*" })
    }
}

# ---------- 1. 停止已在运行的本项目服务 ----------
$running = @(Get-RunningServices)
if ($running.Count -gt 0) {
    Write-Host "[ZLF] 检测到旧服务仍在运行，先自动停止（否则 jar 被占用，构建会失败）..." -ForegroundColor Yellow
    foreach ($p in $running) {
        Write-Host ("      结束进程 PID={0}" -f $p.ProcessId) -ForegroundColor DarkYellow
        Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue
    }
    for ($i = 0; $i -lt 15; $i++) {
        Start-Sleep -Seconds 1
        if (@(Get-RunningServices).Count -eq 0) { break }
    }
    if (@(Get-RunningServices).Count -gt 0) {
        Write-Host "[ZLF] 旧服务未能全部停止，请先运行 scripts\stop-all.ps1 后重试" -ForegroundColor Red
        exit 1
    }
    Start-Sleep -Seconds 1
    Write-Host "[ZLF] 旧服务已停止" -ForegroundColor Green
} else {
    Write-Host "[ZLF] 未发现正在运行的本项目服务" -ForegroundColor DarkGray
}

# ---------- 2. 确认 Nacos 已启动 ----------
$nacosUp = $false
try { $nacosUp = [bool](Get-NetTCPConnection -LocalPort 8848 -State Listen -ErrorAction SilentlyContinue) } catch { $nacosUp = $false }
if (-not $nacosUp) {
    Write-Host "[ZLF] Nacos 未运行（8848 未监听），正在自动启动 Nacos..." -ForegroundColor Yellow
    & powershell -ExecutionPolicy Bypass -File (Join-Path $PSScriptRoot "start-nacos.ps1")
    if ($LASTEXITCODE -ne 0) {
        Write-Host "[ZLF] Nacos 启动失败，已停止启动。请先运行 scripts\start-nacos.ps1 排查。" -ForegroundColor Red
        exit 1
    }
}

# ---------- 3. 构建 ----------
if (-not $SkipBuild) {
    $mvn = "E:\idea\plugins\maven\lib\maven3\bin\mvn.cmd"
    if (-not (Test-Path $mvn)) {
        Write-Host "[ZLF] 未找到 IDEA 内置 Maven：$mvn" -ForegroundColor Red
        Write-Host "      可先手动执行：mvn -DskipTests clean package" -ForegroundColor Yellow
        exit 1
    }
    Write-Host "[ZLF] 正在构建项目（mvn -B -DskipTests clean package）..." -ForegroundColor Yellow
    Push-Location $projectRoot
    & $mvn -B -DskipTests clean package
    $buildCode = $LASTEXITCODE
    Pop-Location
    if ($buildCode -ne 0) {
        Write-Host "[ZLF] 构建失败，已停止启动" -ForegroundColor Red
        Write-Host "      请查看上方 Maven 报错。若出现 Failed to delete ...jar，说明仍有进程占用 jar：" -ForegroundColor Yellow
        Write-Host "      先执行 scripts\stop-all.ps1，再重新运行 scripts\start-all.ps1。" -ForegroundColor Yellow
        exit $buildCode
    }
    Write-Host "[ZLF] 构建成功" -ForegroundColor Green
}

# ---------- 4. 启动 4 个服务 ----------
$logDir = Join-Path $projectRoot "logs"
New-Item -ItemType Directory -Force -Path $logDir | Out-Null
foreach ($svc in $services) {
    $jarPath = Join-Path $projectRoot $svc.Jar
    if (-not (Test-Path $jarPath)) {
        Write-Host "[ZLF] 未找到构建产物：$jarPath" -ForegroundColor Red
        exit 1
    }
    $logFile = Join-Path $logDir ("{0}.log" -f $svc.Name)
    Write-Host "[ZLF] 启动 $($svc.Name)（端口 $($svc.Port)），日志：$logFile" -ForegroundColor Yellow
    Start-Process -FilePath $javaExe `
        -ArgumentList @("-Dfile.encoding=UTF-8", "-jar", "`"$jarPath`"") `
        -WorkingDirectory $projectRoot `
        -RedirectStandardOutput $logFile `
        -RedirectStandardError ($logFile + ".err") `
        -WindowStyle Minimized
    Start-Sleep -Seconds 2
}

# ---------- 5. 等待端口就绪 ----------
Write-Host "[ZLF] 服务启动命令已下发，等待 4 个服务就绪（最多 120 秒）..." -ForegroundColor Yellow
$deadline = (Get-Date).AddSeconds(120)
$readyPorts = @{}
while ((Get-Date) -lt $deadline) {
    foreach ($svc in $services) {
        if ($readyPorts.ContainsKey($svc.Port)) { continue }
        try {
            if (Get-NetTCPConnection -LocalPort $svc.Port -State Listen -ErrorAction SilentlyContinue) {
                $readyPorts[$svc.Port] = $true
                Write-Host ("      [就绪] {0} : http://localhost:{1}" -f $svc.Name, $svc.Port) -ForegroundColor Green
            }
        } catch { }
    }
    if ($readyPorts.Count -ge $services.Count) { break }
    Start-Sleep -Seconds 2
}

if ($readyPorts.Count -lt $services.Count) {
    $missing = @()
    foreach ($svc in $services) {
        if (-not $readyPorts.ContainsKey($svc.Port)) { $missing += ("{0}({1})" -f $svc.Name, $svc.Port) }
    }
    Write-Host ("[ZLF] 以下服务在 120 秒内未就绪：{0}" -f ($missing -join "、")) -ForegroundColor Red
    Write-Host "      请查看 logs\ 下对应日志，或运行 scripts\stop-all.ps1 后重试。" -ForegroundColor Yellow
    exit 1
}

Write-Host ""
Write-Host "[ZLF] 4 个服务已全部就绪，可以访问：" -ForegroundColor Green
Write-Host "      前端账号图录       : http://localhost:8080/"
Write-Host "      网关统一 Swagger   : http://localhost:8080/swagger-ui.html"
Write-Host "      用户服务 Swagger   : http://localhost:8081/swagger-ui.html"
Write-Host "      商品服务 Swagger   : http://localhost:8082/swagger-ui.html"
Write-Host "      订单服务 Swagger   : http://localhost:8083/swagger-ui.html"
Write-Host "      Nacos 控制台       : http://localhost:8848/nacos"
Write-Host "      停止全部服务       : powershell -ExecutionPolicy Bypass -File .\scripts\stop-all.ps1"
