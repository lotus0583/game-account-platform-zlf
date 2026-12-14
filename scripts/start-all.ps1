# =============================================================================
# 一键启动脚本（zlf / WEFW-XYES）
# 用法：powershell -ExecutionPolicy Bypass -File .\scripts\start-all.ps1
# 前置：已初始化数据库、已启动 Nacos
# 说明：构建完成后依次在新窗口启动 4 个服务（gateway 8080 / user 8081 / product 8082 / order 8083）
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

if (-not $SkipBuild) {
    $mvn = "E:\idea\plugins\maven\lib\maven3\bin\mvn.cmd"
    if (-not (Test-Path $mvn)) {
        Write-Host "[ZLF] 未找到 IDEA 内置 Maven：$mvn" -ForegroundColor Red
        Write-Host "      可先手动执行：mvn -DskipTests clean package" -ForegroundColor Yellow
        exit 1
    }
    Write-Host "[ZLF] 正在构建项目..." -ForegroundColor Yellow
    Push-Location $projectRoot
    & $mvn -B -DskipTests clean package
    $buildCode = $LASTEXITCODE
    Pop-Location
    if ($buildCode -ne 0) {
        Write-Host "[ZLF] 构建失败，已停止启动" -ForegroundColor Red
        exit $buildCode
    }
}

$services = @(
    @{ Name = "user-service-zlf";    Port = 8081; Jar = "user-service-zlf\target\user-service-zlf-1.0.0.jar" },
    @{ Name = "product-service-zlf"; Port = 8082; Jar = "product-service-zlf\target\product-service-zlf-1.0.0.jar" },
    @{ Name = "order-service-zlf";   Port = 8083; Jar = "order-service-zlf\target\order-service-zlf-1.0.0.jar" },
    @{ Name = "gateway-service-zlf"; Port = 8080; Jar = "gateway-service-zlf\target\gateway-service-zlf-1.0.0.jar" }
)

foreach ($svc in $services) {
    $jarPath = Join-Path $projectRoot $svc.Jar
    if (-not (Test-Path $jarPath)) {
        Write-Host "[ZLF] 未找到构建产物：$jarPath" -ForegroundColor Red
        exit 1
    }
    $logDir = Join-Path $projectRoot "logs"
    New-Item -ItemType Directory -Force -Path $logDir | Out-Null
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

Write-Host ""
Write-Host "[ZLF] 服务启动命令已下发，请等待约 30 秒后访问：" -ForegroundColor Green
Write-Host "      网关统一 Swagger : http://localhost:8080/swagger-ui.html"
Write-Host "      用户服务 Swagger : http://localhost:8081/swagger-ui.html"
Write-Host "      商品服务 Swagger : http://localhost:8082/swagger-ui.html"
Write-Host "      订单服务 Swagger : http://localhost:8083/swagger-ui.html"
Write-Host "      Nacos 控制台      : http://localhost:8848/nacos"
Write-Host "      停止全部服务： powershell -ExecutionPolicy Bypass -File .\scripts\stop-all.ps1"
