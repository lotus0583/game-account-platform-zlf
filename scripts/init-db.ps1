# =============================================================================
# 数据库初始化脚本（zlf / WEFW-XYES）
# 作用：依次执行 sql/00~03 脚本，创建 3 个逻辑数据库、数据表与初始化数据
# 用法：powershell -ExecutionPolicy Bypass -File .\scripts\init-db.ps1
# =============================================================================
param(
    [string]$MysqlHome = "E:\javaqm\mysql-8.4.7-winx64",
    [string]$MysqlUser = "root",
    [string]$MysqlPassword = "root"
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$sqlDir = Join-Path $projectRoot "sql"
$mysqlExe = Join-Path $MysqlHome "bin\mysql.exe"

if (-not (Test-Path $mysqlExe)) {
    Write-Host "[ZLF] 未找到 mysql.exe：$mysqlExe" -ForegroundColor Red
    Write-Host "      请通过 -MysqlHome 参数指定 MySQL 安装目录，例如：" -ForegroundColor Yellow
    Write-Host "      powershell -File .\scripts\init-db.ps1 -MysqlHome `"D:\mysql-8.0.33`"" -ForegroundColor Yellow
    exit 1
}

$files = @(
    "00-create-databases-zlf.sql",
    "01-init-user-db-zlf.sql",
    "02-init-product-db-zlf.sql",
    "03-init-order-db-zlf.sql"
)

Write-Host "==================================================" -ForegroundColor Cyan
Write-Host " 游戏账号交易平台（zlf）数据库初始化" -ForegroundColor Cyan
Write-Host " MySQL: $mysqlExe" -ForegroundColor Cyan
Write-Host "==================================================" -ForegroundColor Cyan

$tempOut = Join-Path $env:TEMP ("zlf-mysql-{0}.out" -f (Get-Random))
$tempErr = Join-Path $env:TEMP ("zlf-mysql-{0}.err" -f (Get-Random))

foreach ($file in $files) {
    $fullPath = Join-Path $sqlDir $file
    if (-not (Test-Path $fullPath)) {
        Write-Host "[ZLF] 脚本不存在：$fullPath" -ForegroundColor Red
        exit 1
    }
    Write-Host "[ZLF] 正在执行：$file" -ForegroundColor Yellow
    $proc = Start-Process -FilePath $mysqlExe `
        -ArgumentList @("--default-character-set=utf8mb4", "-u$MysqlUser", "-p$MysqlPassword") `
        -RedirectStandardInput $fullPath -RedirectStandardOutput $tempOut -RedirectStandardError $tempErr `
        -NoNewWindow -Wait -PassThru
    if ($proc.ExitCode -ne 0) {
        Write-Host "[ZLF] 执行失败：$file（退出码 $($proc.ExitCode)）" -ForegroundColor Red
        Get-Content $tempErr -ErrorAction SilentlyContinue | Write-Host
        exit $proc.ExitCode
    }
}

Write-Host "[ZLF] 数据库初始化完成：game_user_zlf / game_product_zlf / game_order_zlf" -ForegroundColor Green
Write-Host "[ZLF] 演示账号：admin / seller01 / seller02 / buyer01 / buyer02，统一密码 123456" -ForegroundColor Green

Remove-Item $tempOut, $tempErr -ErrorAction SilentlyContinue
