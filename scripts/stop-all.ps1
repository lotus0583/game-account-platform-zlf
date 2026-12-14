# =============================================================================
# 停止全部服务脚本（zlf / WEFW-XYES）
# 用法：powershell -ExecutionPolicy Bypass -File .\scripts\stop-all.ps1
# 说明：仅结束本项目 4 个服务 jar 对应的 java 进程，不影响其他 Java 程序
# =============================================================================
$ErrorActionPreference = "Continue"
$jars = @("user-service-zlf", "product-service-zlf", "order-service-zlf", "gateway-service-zlf")

$processes = Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" |
    Where-Object { $line = $_.CommandLine; $line -and ($jars | Where-Object { $line -like "*$_*" }) }

if (-not $processes) {
    Write-Host "[ZLF] 未发现正在运行的本项目服务进程" -ForegroundColor Yellow
} else {
    foreach ($p in $processes) {
        Write-Host "[ZLF] 结束进程 PID=$($p.ProcessId) : $($p.CommandLine)" -ForegroundColor Yellow
        Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue
    }
    Write-Host "[ZLF] 本项目服务已全部停止" -ForegroundColor Green
}

Write-Host "[ZLF] 提示：Nacos 如需停止，请执行 tools-zlf\nacos\bin\shutdown.cmd" -ForegroundColor Cyan
