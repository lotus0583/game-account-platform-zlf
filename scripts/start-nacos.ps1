# =============================================================================
# Nacos 启动脚本（zlf / WEFW-XYES）
# 用法：powershell -ExecutionPolicy Bypass -File .\scripts\start-nacos.ps1
# 说明：Nacos 单机模式运行在 8848 端口，控制台 http://localhost:8848/nacos
#       新版脚本在后台启动 Nacos 并等待就绪后立即返回；
#       （旧版用 cmd /c startup.cmd 会一直占用当前终端，直到 Nacos 退出）
# =============================================================================
param(
    [string]$NacosHome = "E:\springqm\tools-zlf\nacos",
    [string]$JavaHome = "E:\jdk-17.0.16"
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path (Join-Path $NacosHome "bin\startup.cmd"))) {
    Write-Host "[ZLF] 未找到 Nacos：$NacosHome" -ForegroundColor Red
    Write-Host "      Nacos 不是项目源码的一部分，请确认工作区 tools-zlf 目录下的 Nacos 是否完整。" -ForegroundColor Yellow
    exit 1
}

if (-not (Test-Path (Join-Path $JavaHome "bin\java.exe"))) {
    Write-Host "[ZLF] 未找到 JDK：$JavaHome，请通过 -JavaHome 指定 JDK 17 目录" -ForegroundColor Red
    exit 1
}

$env:JAVA_HOME = $JavaHome
$env:PATH = "$JavaHome\bin;$env:PATH"

# 已在运行则直接返回
$running = Get-NetTCPConnection -LocalPort 8848 -State Listen -ErrorAction SilentlyContinue
if ($running) {
    Write-Host "[ZLF] Nacos 已在运行（8848）：http://localhost:8848/nacos" -ForegroundColor Green
    exit 0
}

$logDir = Join-Path $NacosHome "logs"
New-Item -ItemType Directory -Force -Path $logDir | Out-Null
$outLog = Join-Path $logDir "start.out"
$errLog = Join-Path $logDir "start.err"

Write-Host "[ZLF] 正在后台启动 Nacos（standalone）..." -ForegroundColor Yellow
# Nacos 自带的 startup.cmd 是前台运行（最后一行 %COMMAND% 不会返回），
# 这里用 Start-Process 把它放到后台并重定向输出，脚本继续轮询 8848，就绪后返回，
# 当前终端不会被 Nacos 占用。
Start-Process -FilePath "cmd.exe" `
    -ArgumentList @("/c", "startup.cmd -m standalone") `
    -WorkingDirectory (Join-Path $NacosHome "bin") `
    -RedirectStandardOutput $outLog `
    -RedirectStandardError $errLog `
    -WindowStyle Hidden

# 等待就绪（最多 90 秒）
for ($i = 1; $i -le 90; $i++) {
    Start-Sleep -Seconds 1
    try {
        $resp = Invoke-WebRequest -Uri "http://127.0.0.1:8848/nacos/v1/console/health/readiness" -UseBasicParsing -TimeoutSec 2
        if ($resp.StatusCode -eq 200) {
            Write-Host "[ZLF] Nacos 启动成功：http://localhost:8848/nacos （默认账号 nacos/nacos）" -ForegroundColor Green
            Write-Host "      Nacos 在后台运行，当前终端可继续输入命令；日志：$outLog" -ForegroundColor DarkGray
            exit 0
        }
    } catch {
        # 继续等待
    }
}
Write-Host "[ZLF] Nacos 启动超时，请查看 $outLog" -ForegroundColor Red
exit 1
