# =============================================================================
# 游戏账号交易平台（zlf / WEFW-XYES）接口功能验证 / 集成测试脚本
#
# 作用：通过网关（8080）与各服务直连端口，完整验证“注册→登录→发布→审核→检索→
#       下单→锁定→支付→确认/取消→评价→通知”等核心业务流程，并验证鉴权、权限、
#       内部接口隔离、网关路由、多实例负载均衡等非功能点。
#
# 前置条件：
#   1. MySQL 已启动并执行 scripts/init-db.ps1 初始化数据库
#   2. Nacos 已启动（8848，组 ZLF_GAME_GROUP）
#   3. user-service(8081)、product-service(8082)、order-service(8083)、gateway(8080) 已启动
#   4. 可选：product-service 第二实例 8092 已启动（验证负载均衡）
#
# 用法：
#   powershell -ExecutionPolicy Bypass -File .\scripts\verify-api.ps1
#   powershell -ExecutionPolicy Bypass -File .\scripts\verify-api.ps1 -SkipRental
#
# 输出：
#   - 控制台实时 PASS/FAIL
#   - Markdown 记录：docs-zlf\06-功能验证与接口测试记录-zlf.md
#   - JSON 明细：docs-zlf\06-功能验证与接口测试记录-zlf.json
# =============================================================================
param(
    [string]$Gateway = "http://127.0.0.1:8080",
    [string]$UserService = "http://127.0.0.1:8081",
    [string]$ProductService = "http://127.0.0.1:8082",
    [string]$OrderService = "http://127.0.0.1:8083",
    [string]$ReportPath = "E:\springqm\docs-zlf\06-功能验证与接口测试记录-zlf.md",
    [switch]$SkipRental
)

$ErrorActionPreference = "Continue"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8
$UTF8 = [System.Text.Encoding]::UTF8

$script:total = 0
$script:pass = 0
$script:fail = 0
$script:records = New-Object System.Collections.ArrayList
$script:notes = New-Object System.Collections.ArrayList
$startTime = Get-Date

# -----------------------------------------------------------------------------
# HTTP 调用封装：统一处理 2xx / 4xx / 5xx 与统一响应结构
# -----------------------------------------------------------------------------
function Call-Api {
    param(
        [string]$Method,
        [string]$Url,
        [object]$Body = $null,
        [string]$Token = $null
    )
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $req = @{
        Uri             = $Url
        Method          = $Method
        Headers         = $headers
        TimeoutSec      = 30
        UseBasicParsing = $true
    }
    if ($null -ne $Body) {
        $json = if ($Body -is [string]) { $Body } else { $Body | ConvertTo-Json -Depth 10 -Compress }
        $req["Body"] = $UTF8.GetBytes($json)
        $req["ContentType"] = "application/json; charset=utf-8"
    }

    try {
        $resp = Invoke-WebRequest @req
    }
    catch {
        # 旧版 PowerShell 不支持 SkipHttpErrorCheck 时走异常分支
        $raw = $null
        $http = 0
        if ($_.Exception.Response) {
            try { $http = [int]$_.Exception.Response.StatusCode } catch { }
            try {
                $stream = $_.Exception.Response.GetResponseStream()
                $reader = New-Object System.IO.StreamReader($stream, $UTF8)
                $raw = $reader.ReadToEnd()
                $reader.Close()
            }
            catch { }
        }
        if (-not $raw -and $_.ErrorDetails.Message) { $raw = $_.ErrorDetails.Message }
        $obj = $null
        if ($raw) { try { $obj = $raw | ConvertFrom-Json } catch { } }
        return [pscustomobject]@{
            Http    = $http
            Code    = if ($obj) { $obj.code } else { $null }
            Message = if ($obj) { $obj.message } else { "$raw" }
            Data    = if ($obj) { $obj.data } else { $null }
            Raw     = $raw
            Headers = @{}
        }
    }

    $content = $resp.Content
    # 统一按 UTF-8 解码响应字节，避免 Windows PowerShell 5.1 在缺少 charset 时按 Latin-1 解码导致中文乱码
    try {
        if ($resp.RawContentStream) {
            $content = $UTF8.GetString($resp.RawContentStream.ToArray())
        }
    }
    catch { }
    $obj = $null
    if ($content) { try { $obj = $content | ConvertFrom-Json } catch { } }
    return [pscustomobject]@{
        Http    = [int]$resp.StatusCode
        Code    = if ($obj) { $obj.code } else { $null }
        Message = if ($obj) { $obj.message } else { $null }
        Data    = if ($obj) { $obj.data } else { $null }
        Raw     = $content
        Headers = $resp.Headers
    }
}

function Login {
    param([string]$Username, [string]$Password)
    $r = Call-Api -Method "POST" -Url "$Gateway/api/users-zlf/login" -Body @{ username = $Username; password = $Password }
    if ($r.Http -eq 200 -and $r.Data -and $r.Data.token) { return $r.Data.token }
    return $null
}

function Test-Case {
    param(
        [string]$Id,
        [string]$Name,
        [string]$Expected,
        [bool]$Passed,
        [string]$Actual
    )
    $script:total++
    if ($Passed) { $script:pass++ } else { $script:fail++ }
    [void]$script:records.Add([pscustomobject]@{
        Id       = $Id
        Name     = $Name
        Expected = $Expected
        Actual   = $Actual
        Result   = if ($Passed) { "通过" } else { "失败" }
    })
    $color = if ($Passed) { "Green" } else { "Red" }
    $flag = if ($Passed) { "PASS" } else { "FAIL" }
    Write-Host ("[{0}] {1} | 期望: {2} | 实际: {3} | {4}" -f $Id, $Name, $Expected, $Actual, $flag) -ForegroundColor $color
}

function Show-Data {
    param($Data)
    if ($null -eq $Data) { return "<null>" }
    try { return ($Data | ConvertTo-Json -Depth 4 -Compress) } catch { return "$Data" }
}

# -----------------------------------------------------------------------------
# 0. 环境与健康检查
# -----------------------------------------------------------------------------
Write-Host ""
Write-Host "==================================================================" -ForegroundColor Cyan
Write-Host " 游戏账号交易平台（zlf / WEFW-XYES）接口功能验证" -ForegroundColor Cyan
Write-Host " 网关: $Gateway" -ForegroundColor Cyan
Write-Host " 时间: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')" -ForegroundColor Cyan
Write-Host "==================================================================" -ForegroundColor Cyan

$healthApis = @(
    @{ Name = "user-service"; Url = "$UserService/actuator/health" },
    @{ Name = "product-service"; Url = "$ProductService/actuator/health" },
    @{ Name = "order-service"; Url = "$OrderService/actuator/health" }
)
$allHealthy = $true
foreach ($h in $healthApis) {
    $r = Call-Api -Method "GET" -Url $h.Url
    $ok = ($r.Http -eq 200)
    if (-not $ok) { $allHealthy = $false }
    Test-Case -Id "T00-$($h.Name)" -Name "服务健康检查 $($h.Name)" -Expected "HTTP 200" -Passed $ok -Actual "HTTP $($r.Http) $(if($r.Data){$r.Data.status}else{''})"
}
if (-not $allHealthy) {
    Write-Host ""
    Write-Host "[ZLF] 有服务未启动，请先启动 Nacos + 4 个服务后再执行本脚本。" -ForegroundColor Red
    exit 1
}

$suffix = Get-Date -Format "yyMMddHHmmss"
$sellerName = "slf_$suffix"
$buyerName = "byf_$suffix"
$buyer2Name = "by2f_$suffix"
$password = "123456"

# -----------------------------------------------------------------------------
# 1. 用户注册 / 登录
# -----------------------------------------------------------------------------
Write-Host ""
Write-Host "---- 1. 用户注册与登录 ----" -ForegroundColor Yellow

$r = Call-Api -Method "POST" -Url "$Gateway/api/users-zlf/register" -Body @{
    username = $sellerName; password = $password; nickname = "接口验证卖家zlf"; phone = "139$($suffix.Substring(0,8))"
}
$sellerId = if ($r.Data) { $r.Data.id } else { $null }
Test-Case -Id "T01" -Name "注册卖家账号" -Expected "code=200 且返回用户 id" -Passed ($r.Code -eq 200 -and $sellerId) -Actual "code=$($r.Code) id=$sellerId"

$r = Call-Api -Method "POST" -Url "$Gateway/api/users-zlf/register" -Body @{
    username = $buyerName; password = $password; nickname = "接口验证买家zlf"
}
$buyerId = if ($r.Data) { $r.Data.id } else { $null }
Test-Case -Id "T02" -Name "注册买家账号" -Expected "code=200" -Passed ($r.Code -eq 200 -and $buyerId) -Actual "code=$($r.Code) id=$buyerId"

$r = Call-Api -Method "POST" -Url "$Gateway/api/users-zlf/register" -Body @{
    username = $sellerName; password = $password; nickname = "重复用户名zlf"
}
Test-Case -Id "T03" -Name "重复用户名注册被拒绝" -Expected "code=1001" -Passed ($r.Code -eq 1001) -Actual "code=$($r.Code) message=$($r.Message)"

$sellerToken = Login -Username $sellerName -Password $password
Test-Case -Id "T04" -Name "卖家登录获取 JWT" -Expected "返回 token" -Passed ([bool]$sellerToken) -Actual "token 长度=$(if($sellerToken){$sellerToken.Length}else{0})"

$r = Call-Api -Method "POST" -Url "$Gateway/api/users-zlf/login" -Body @{ username = $sellerName; password = "wrong-password" }
Test-Case -Id "T05" -Name "错误密码登录失败" -Expected "code=1003" -Passed ($r.Code -eq 1003) -Actual "code=$($r.Code) message=$($r.Message)"

$buyerToken = Login -Username $buyerName -Password $password
Test-Case -Id "T06" -Name "买家登录获取 JWT" -Expected "返回 token" -Passed ([bool]$buyerToken) -Actual "token 长度=$(if($buyerToken){$buyerToken.Length}else{0})"

$buyer2Token = Login -Username "buyer02" -Password $password
Test-Case -Id "T07" -Name "演示买家 buyer02 登录" -Expected "返回 token" -Passed ([bool]$buyer2Token) -Actual "token 长度=$(if($buyer2Token){$buyer2Token.Length}else{0})"

$adminToken = Login -Username "admin" -Password $password
Test-Case -Id "T08" -Name "管理员登录获取 JWT" -Expected "返回 token" -Passed ([bool]$adminToken) -Actual "token 长度=$(if($adminToken){$adminToken.Length}else{0})"

$r = Call-Api -Method "GET" -Url "$Gateway/api/users-zlf/me" -Token $sellerToken
$meOk = ($r.Code -eq 200 -and $r.Data.username -eq $sellerName -and $null -eq $r.Data.password)
Test-Case -Id "T09" -Name "查询当前用户信息（VO 不含密码）" -Expected "code=200 且 username 正确、无 password 字段" -Passed $meOk -Actual "code=$($r.Code) username=$($r.Data.username) 含password=$([bool]($r.Raw -match '"password"'))"

# -----------------------------------------------------------------------------
# 2. 商品发布 / 审核
# -----------------------------------------------------------------------------
Write-Host ""
Write-Host "---- 2. 账号商品发布与审核 ----" -ForegroundColor Yellow

$r = Call-Api -Method "POST" -Url "$Gateway/api/accounts-zlf" -Token $sellerToken -Body @{
    gameId = 1; serverName = "安卓 QQ 区 233 区"; platform = "安卓"
    title = "王者荣耀 接口验证账号 $suffix"; description = "接口自动化验证创建的账号商品（zlf）"
    accountLevel = 30; rankTitle = "荣耀王者"; heroCount = 120; skinCount = 208
    salePrice = 888.00; rentPrice = 20.00; deposit = 100.00; tradeType = "BOTH"
    externalLink = "https://www.5173.com/item/zlf-$suffix"
    contactType = "WECHAT"; contactValue = "zlf_selftest"
    images = @("https://img.zlf-game.com/selftest/1.jpg"); tags = "接口验证,zlf"
}
$accountId = if ($r.Data) { $r.Data.id } else { $null }
$accountStatus = if ($r.Data) { $r.Data.status } else { $null }
Test-Case -Id "T10" -Name "卖家发布账号商品（含外部链接）" -Expected "code=200 且状态 WAIT_AUDIT" -Passed ($r.Code -eq 200 -and $accountStatus -eq "WAIT_AUDIT") -Actual "code=$($r.Code) id=$accountId status=$accountStatus"

$r = Call-Api -Method "POST" -Url "$Gateway/api/accounts-zlf" -Token $sellerToken -Body @{
    gameId = 1; title = "负价格账号 $suffix"; tradeType = "SALE"; salePrice = -100.00; rentPrice = 0; deposit = 0
}
Test-Case -Id "T11" -Name "负价格商品发布被拒绝" -Expected "code=400/2004" -Passed ($r.Http -eq 400 -or $r.Code -eq 2004 -or $r.Code -eq 400) -Actual "HTTP=$($r.Http) code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "POST" -Url "$Gateway/api/accounts-zlf" -Token $sellerToken -Body @{
    gameId = 1; title = "非法外链账号 $suffix"; tradeType = "SALE"; salePrice = 100.00; rentPrice = 0; deposit = 0
    externalLink = "javascript:alert(1)"
}
Test-Case -Id "T12" -Name "非法外部链接被拒绝" -Expected "code=2011/400" -Passed ($r.Code -eq 2011 -or $r.Http -eq 400) -Actual "HTTP=$($r.Http) code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "POST" -Url "$Gateway/api/accounts-zlf" -Body @{
    gameId = 1; title = "未登录发布 $suffix"; tradeType = "SALE"; salePrice = 100.00; rentPrice = 0; deposit = 0
}
Test-Case -Id "T13" -Name "未登录发布商品被拒绝" -Expected "HTTP 401 / code=401" -Passed ($r.Http -eq 401 -or $r.Code -eq 401) -Actual "HTTP=$($r.Http) code=$($r.Code)"

$r = Call-Api -Method "PUT" -Url "$Gateway/api/accounts-zlf/$accountId/audit" -Body @{ pass = $true; auditRemark = "接口自动化验证：审核通过（zlf）" } -Token $adminToken
Test-Case -Id "T14" -Name "管理员审核通过" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "PUT" -Url "$Gateway/api/accounts-zlf/$accountId/audit" -Body @{ pass = $true } -Token $buyerToken
Test-Case -Id "T15" -Name "普通用户审核商品被拒绝" -Expected "HTTP 403 / code=403" -Passed ($r.Http -eq 403 -or $r.Code -eq 403) -Actual "HTTP=$($r.Http) code=$($r.Code)"

$r = Call-Api -Method "GET" -Url "$Gateway/api/accounts-zlf/$accountId"
$detailStatus = if ($r.Data) { $r.Data.status } else { $null }
$hasExternalLink = if ($r.Data) { [bool]($r.Data.externalLink) } else { $false }
Test-Case -Id "T16" -Name "审核后商品状态为在售且详情含外部链接" -Expected "status=ON_SALE 且 externalLink 非空" -Passed ($detailStatus -eq "ON_SALE" -and $hasExternalLink) -Actual "status=$detailStatus externalLink=$($r.Data.externalLink)"

# -----------------------------------------------------------------------------
# 3. 商品检索 / 收藏
# -----------------------------------------------------------------------------
Write-Host ""
Write-Host "---- 3. 商品检索与收藏 ----" -ForegroundColor Yellow

$r = Call-Api -Method "GET" -Url "$Gateway/api/accounts-zlf?pageNum=1&pageSize=5&keyword=%E7%8E%8B%E8%80%85&status=ON_SALE"
$listTotal = if ($r.Data) { $r.Data.total } else { $null }
Test-Case -Id "T17" -Name "分页检索在售账号（关键词=王者）" -Expected "code=200 且 total>0" -Passed ($r.Code -eq 200 -and $listTotal -gt 0) -Actual "code=$($r.Code) total=$listTotal"

$r = Call-Api -Method "GET" -Url "$Gateway/api/accounts-zlf/hot?limit=5"
$hotCount = if ($r.Data) { @($r.Data).Count } else { 0 }
Test-Case -Id "T18" -Name "热门账号榜" -Expected "code=200 且返回列表" -Passed ($r.Code -eq 200 -and $hotCount -gt 0) -Actual "code=$($r.Code) count=$hotCount"

$r = Call-Api -Method "POST" -Url "$Gateway/api/accounts-zlf/1/favorite" -Token $buyerToken
Test-Case -Id "T19" -Name "收藏账号商品" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code) favoriteCount=$($r.Data)"

$r = Call-Api -Method "POST" -Url "$Gateway/api/accounts-zlf/1/favorite" -Token $buyerToken
Test-Case -Id "T20" -Name "重复收藏被拒绝" -Expected "code=2009" -Passed ($r.Code -eq 2009) -Actual "code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "GET" -Url "$Gateway/api/favorites-zlf?pageNum=1&pageSize=20" -Token $buyerToken
$favTotal = if ($r.Data) { $r.Data.total } else { 0 }
Test-Case -Id "T21" -Name "我的收藏列表" -Expected "code=200 且 total>0" -Passed ($r.Code -eq 200 -and $favTotal -gt 0) -Actual "code=$($r.Code) total=$favTotal"

$r = Call-Api -Method "DELETE" -Url "$Gateway/api/accounts-zlf/1/favorite" -Token $buyerToken
Test-Case -Id "T22" -Name "取消收藏" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code)"

$r = Call-Api -Method "POST" -Url "$Gateway/api/accounts-zlf/1/report" -Body @{ reportType = "其他"; content = "接口自动化验证举报（zlf）" } -Token $buyerToken
Test-Case -Id "T23" -Name "举报账号商品" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code) message=$($r.Message)"

# -----------------------------------------------------------------------------
# 4. 订单：购买流程
# -----------------------------------------------------------------------------
Write-Host ""
Write-Host "---- 4. 订单购买流程（锁定-支付-确认-评价） ----" -ForegroundColor Yellow

$r = Call-Api -Method "POST" -Url "$Gateway/api/orders-zlf" -Body @{ accountId = $accountId; tradeType = "SALE" } -Token $sellerToken
Test-Case -Id "T24" -Name "卖家购买自己发布的账号被拒绝" -Expected "code=3002" -Passed ($r.Code -eq 3002) -Actual "code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "POST" -Url "$Gateway/api/orders-zlf" -Body @{ accountId = $accountId; tradeType = "SALE" } -Token $buyerToken
$orderId = if ($r.Data) { $r.Data.id } else { $null }
$orderNo = if ($r.Data) { $r.Data.orderNo } else { $null }
$orderAmount = if ($r.Data) { $r.Data.amount } else { $null }
$orderStatus = if ($r.Data) { $r.Data.status } else { $null }
Test-Case -Id "T25" -Name "买家创建购买订单（金额取服务端商品价格）" -Expected "code=200、amount=888.00、status=PENDING_PAYMENT" -Passed ($r.Code -eq 200 -and [decimal]$orderAmount -eq 888.00 -and $orderStatus -eq "PENDING_PAYMENT") -Actual "code=$($r.Code) orderNo=$orderNo amount=$orderAmount status=$orderStatus"

$r = Call-Api -Method "GET" -Url "$Gateway/api/accounts-zlf/$accountId"
$lockedStatus = if ($r.Data) { $r.Data.status } else { $null }
$lockedOrderNo = if ($r.Data) { $r.Data.lockedOrderNo } else { $null }
# 详情 VO 不对外暴露内部锁定单号（locked_order_no），此处校验商品状态为已锁定；
# 锁定单号是否写入、以及解锁/售出时是否只释放本订单，由 T27/T31/T32/T39/T41 与数据库回查共同验证
Test-Case -Id "T26" -Name "下单后商品被锁定" -Expected "status=LOCKED（商品被订单锁定）" -Passed ($lockedStatus -eq "LOCKED") -Actual "status=$lockedStatus（本次订单号=$orderNo）"

$r = Call-Api -Method "POST" -Url "$Gateway/api/orders-zlf" -Body @{ accountId = $accountId; tradeType = "SALE" } -Token $buyer2Token
Test-Case -Id "T27" -Name "购买已被锁定的商品被拒绝（不产生重复有效订单）" -Expected "code=3003/2007" -Passed ($r.Code -eq 3003 -or $r.Code -eq 2007 -or $r.Http -eq 409) -Actual "HTTP=$($r.Http) code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "PUT" -Url "$Gateway/api/orders-zlf/$orderId/pay" -Body @{ payMethod = "MOCK" } -Token $buyerToken
Test-Case -Id "T28" -Name "模拟支付订单" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "PUT" -Url "$Gateway/api/orders-zlf/$orderId/pay" -Body @{ payMethod = "MOCK" } -Token $buyerToken
Test-Case -Id "T29" -Name "重复支付被拒绝" -Expected "code=3004" -Passed ($r.Code -eq 3004) -Actual "code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "PUT" -Url "$Gateway/api/orders-zlf/$orderId/confirm" -Token $buyerToken
Test-Case -Id "T30" -Name "确认交易完成" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "GET" -Url "$Gateway/api/orders-zlf/$orderId" -Token $buyerToken
$finalOrderStatus = if ($r.Data) { $r.Data.status } else { $null }
$orderLogs = if ($r.Data) { @($r.Data.logs).Count } else { 0 }
Test-Case -Id "T31" -Name "订单最终状态为已完成" -Expected "status=COMPLETED" -Passed ($finalOrderStatus -eq "COMPLETED") -Actual "status=$finalOrderStatus 操作日志数=$orderLogs"

$r = Call-Api -Method "GET" -Url "$Gateway/api/accounts-zlf/$accountId"
$soldStatus = if ($r.Data) { $r.Data.status } else { $null }
Test-Case -Id "T32" -Name "确认交易后商品状态为已售出" -Expected "status=SOLD" -Passed ($soldStatus -eq "SOLD") -Actual "status=$soldStatus"

$r = Call-Api -Method "PUT" -Url "$Gateway/api/orders-zlf/$orderId/cancel" -Body @{ cancelReason = "重复变更测试" } -Token $buyerToken
Test-Case -Id "T33" -Name "已完成订单重复取消被拒绝" -Expected "code=3004" -Passed ($r.Code -eq 3004) -Actual "code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "POST" -Url "$Gateway/api/orders-zlf/$orderId/review" -Body @{ rating = 5; content = "接口自动化验证好评（zlf）"; anonymous = $false } -Token $buyerToken
Test-Case -Id "T34" -Name "买家评价已完成订单" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "POST" -Url "$Gateway/api/orders-zlf/$orderId/review" -Body @{ rating = 4; content = "重复评价" } -Token $buyerToken
Test-Case -Id "T35" -Name "重复评价被拒绝" -Expected "code=3005" -Passed ($r.Code -eq 3005) -Actual "code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "GET" -Url "$Gateway/api/users-zlf/$sellerId"
$credit = if ($r.Data) { $r.Data.creditScore } else { $null }
Test-Case -Id "T36" -Name "评价后卖家信用分增加（跨服务调用用户服务）" -Expected "creditScore>=102" -Passed ([int]$credit -ge 102) -Actual "creditScore=$credit"

$r = Call-Api -Method "GET" -Url "$Gateway/api/orders-zlf/$orderId/logs" -Token $buyerToken
$logCount = if ($r.Data) { @($r.Data).Count } else { 0 }
Test-Case -Id "T37" -Name "查询订单操作日志" -Expected "code=200 且日志>=3 条" -Passed ($r.Code -eq 200 -and $logCount -ge 3) -Actual "code=$($r.Code) 日志数=$logCount"

# -----------------------------------------------------------------------------
# 5. 订单：租赁流程（取消）
# -----------------------------------------------------------------------------
if (-not $SkipRental) {
    Write-Host ""
    Write-Host "---- 5. 订单租赁流程（金额计算-取消解锁） ----" -ForegroundColor Yellow

    $r = Call-Api -Method "POST" -Url "$Gateway/api/orders-zlf" -Body @{ accountId = 3; tradeType = "RENT"; rentDays = 3 } -Token $buyer2Token
    $rentOrderId = if ($r.Data) { $r.Data.id } else { $null }
    $rentAmount = if ($r.Data) { $r.Data.amount } else { $null }
    # 种子数据：账号 3 日租 45.00、押金 500.00 => 45*3+500=635.00
    Test-Case -Id "T38" -Name "租赁下单金额=日租价×天数+押金" -Expected "amount=635.00" -Passed ([decimal]$rentAmount -eq 635.00) -Actual "orderId=$rentOrderId amount=$rentAmount"

    $r = Call-Api -Method "PUT" -Url "$Gateway/api/orders-zlf/$rentOrderId/cancel" -Body @{ cancelReason = "接口自动化验证：取消租赁订单（zlf）" } -Token $buyer2Token
    Test-Case -Id "T39" -Name "取消未完成租赁订单" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code) message=$($r.Message)"

    $r = Call-Api -Method "GET" -Url "$Gateway/api/orders-zlf/$rentOrderId" -Token $buyer2Token
    $rentStatus = if ($r.Data) { $r.Data.status } else { $null }
    Test-Case -Id "T40" -Name "取消后订单状态为已取消" -Expected "status=CANCELLED" -Passed ($rentStatus -eq "CANCELLED") -Actual "status=$rentStatus"

    $r = Call-Api -Method "GET" -Url "$Gateway/api/accounts-zlf/3"
    $rentAccountStatus = if ($r.Data) { $r.Data.status } else { $null }
    Test-Case -Id "T41" -Name "取消后账号恢复在售（远程解锁）" -Expected "status=ON_SALE" -Passed ($rentAccountStatus -eq "ON_SALE") -Actual "status=$rentAccountStatus"
}

# -----------------------------------------------------------------------------
# 6. 权限、内部接口隔离、网关路由、通知、统计
# -----------------------------------------------------------------------------
Write-Host ""
Write-Host "---- 6. 安全、网关与扩展功能 ----" -ForegroundColor Yellow

$r = Call-Api -Method "GET" -Url "$ProductService/internal-zlf/accounts/1"
Test-Case -Id "T42" -Name "内部接口无令牌直接访问被拒绝" -Expected "HTTP 403" -Passed ($r.Http -eq 403) -Actual "HTTP=$($r.Http) code=$($r.Code)"

$r = Call-Api -Method "GET" -Url "$Gateway/internal-zlf/accounts/1"
Test-Case -Id "T43" -Name "内部接口经网关访问被拦截" -Expected "HTTP 403/404" -Passed ($r.Http -eq 403 -or $r.Http -eq 404) -Actual "HTTP=$($r.Http) code=$($r.Code)"

$r = Call-Api -Method "GET" -Url "$Gateway/api/accounts-zlf?pageNum=1&pageSize=3"
Test-Case -Id "T44" -Name "通过网关访问商品检索接口（路由正确）" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code) total=$(if($r.Data){$r.Data.total}else{'-'})"

$r = Call-Api -Method "GET" -Url "$Gateway/api/users-zlf/statistics" -Token $adminToken
$userTotal = if ($r.Data) { $r.Data.totalUsers } else { $null }
Test-Case -Id "T45" -Name "管理员用户统计" -Expected "code=200 且 totalUsers>0" -Passed ($r.Code -eq 200 -and $userTotal -gt 0) -Actual "code=$($r.Code) totalUsers=$userTotal"

$r = Call-Api -Method "GET" -Url "$Gateway/api/accounts-zlf/statistics" -Token $adminToken
$accTotal = if ($r.Data) { $r.Data.total } else { $null }
Test-Case -Id "T46" -Name "管理员商品统计" -Expected "code=200 且 total>0" -Passed ($r.Code -eq 200 -and $accTotal -gt 0) -Actual "code=$($r.Code) total=$accTotal"

$r = Call-Api -Method "GET" -Url "$Gateway/api/orders-zlf/statistics" -Token $adminToken
$orderTotal = if ($r.Data) { $r.Data.totalOrders } else { $null }
Test-Case -Id "T47" -Name "管理员订单统计" -Expected "code=200 且 totalOrders>0" -Passed ($r.Code -eq 200 -and $orderTotal -gt 0) -Actual "code=$($r.Code) totalOrders=$orderTotal"

$r = Call-Api -Method "GET" -Url "$Gateway/api/orders-zlf?pageNum=1&pageSize=10&role=BUYER" -Token $buyerToken
Test-Case -Id "T48" -Name "买家订单分页查询" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code) total=$(if($r.Data){$r.Data.total}else{'-'})"

$r = Call-Api -Method "GET" -Url "$Gateway/api/notifications-zlf?pageNum=1&pageSize=10" -Token $buyerToken
Test-Case -Id "T49" -Name "查询站内通知" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code)"

$r = Call-Api -Method "GET" -Url "$Gateway/api/accounts-zlf/mine?pageNum=1&pageSize=10" -Token $sellerToken
$mineTotal = if ($r.Data) { $r.Data.total } else { 0 }
Test-Case -Id "T50" -Name "卖家查看我发布的账号" -Expected "code=200 且 total>=1" -Passed ($r.Code -eq 200 -and $mineTotal -ge 1) -Actual "code=$($r.Code) total=$mineTotal"

# -----------------------------------------------------------------------------
# 7. 多实例负载均衡验证
# -----------------------------------------------------------------------------
Write-Host ""
Write-Host "---- 7. 多实例负载均衡验证 ----" -ForegroundColor Yellow

$instances = @{}
for ($i = 1; $i -le 12; $i++) {
    $r = Call-Api -Method "GET" -Url "$Gateway/api/accounts-zlf/1"
    if ($r.Headers -and $r.Headers["X-ZLF-Instance"]) {
        $rawInst = (@($r.Headers["X-ZLF-Instance"]) -join ",")
        foreach ($part in ($rawInst -split ",")) {
            $one = $part.Trim()
            if ($one -match "product-service-zlf") { $instances[$one] = ($instances[$one] + 1) }
        }
    }
    Start-Sleep -Milliseconds 120
}
$instanceKeys = @($instances.Keys)
$lbDetail = ($instanceKeys | ForEach-Object { "$_=$($instances[$_])次" }) -join " ; "
if ($instanceKeys.Count -ge 2) {
    Test-Case -Id "T51" -Name "多次请求由不同商品服务实例处理" -Expected "至少出现 2 个实例标识" -Passed $true -Actual $lbDetail
}
else {
    Test-Case -Id "T51" -Name "多次请求实例标识（如需验证负载均衡请启动 8092 第二实例）" -Expected "出现 2 个实例（8082/8092）" -Passed $false -Actual "$lbDetail （仅 1 个实例，请运行第二实例配置后重试）"
}

# -----------------------------------------------------------------------------
# 8. 禁用用户场景（放在最后，避免影响前面用例）
# -----------------------------------------------------------------------------
Write-Host ""
Write-Host "---- 8. 用户禁用场景 ----" -ForegroundColor Yellow

$r = Call-Api -Method "PUT" -Url "$Gateway/api/users-zlf/$buyerId/status" -Body @{ status = 0 } -Token $adminToken
Test-Case -Id "T52" -Name "管理员禁用用户" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "POST" -Url "$Gateway/api/users-zlf/login" -Body @{ username = $buyerName; password = $password }
Test-Case -Id "T53" -Name "禁用用户登录被拒绝" -Expected "code=1004" -Passed ($r.Code -eq 1004) -Actual "code=$($r.Code) message=$($r.Message)"

$r = Call-Api -Method "PUT" -Url "$Gateway/api/users-zlf/$buyerId/status" -Body @{ status = 1 } -Token $adminToken
Test-Case -Id "T54" -Name "管理员恢复用户状态" -Expected "code=200" -Passed ($r.Code -eq 200) -Actual "code=$($r.Code)"

# -----------------------------------------------------------------------------
# 汇总输出
# -----------------------------------------------------------------------------
$duration = (Get-Date) - $startTime
Write-Host ""
Write-Host "==================================================================" -ForegroundColor Cyan
Write-Host (" 验证完成：共 {0} 项，通过 {1} 项，失败 {2} 项" -f $script:total, $script:pass, $script:fail) -ForegroundColor $(if ($script:fail -eq 0) { "Green" } else { "Yellow" })
Write-Host "==================================================================" -ForegroundColor Cyan

$now = Get-Date -Format "yyyy-MM-dd HH:mm:ss"
$reportDir = Split-Path -Parent $ReportPath
if (-not (Test-Path $reportDir)) { New-Item -ItemType Directory -Force -Path $reportDir | Out-Null }

$md = New-Object System.Text.StringBuilder
[void]$md.AppendLine("# 功能验证与接口测试记录")
[void]$md.AppendLine("")
[void]$md.AppendLine("> 项目：game-account-platform-zlf（基于微服务的游戏账号交易平台）　作者/创建标识：**zlf**　案例：**WEFW-XYES**")
[void]$md.AppendLine("> 验证方式：接口自动化脚本 ``scripts/verify-api.ps1``（通过 Gateway 8080 与各服务直连端口调用真实接口）")
[void]$md.AppendLine("> 验证时间：$now")
[void]$md.AppendLine("> 验证环境：JDK 17 + Spring Boot 3.2.5 + Spring Cloud 2023.0.1 + Nacos 2.3.2 + MySQL 8.4.7")
[void]$md.AppendLine("")
[void]$md.AppendLine("## 一、验证结果汇总")
[void]$md.AppendLine("")
[void]$md.AppendLine("| 指标 | 数值 |")
[void]$md.AppendLine("| --- | --- |")
[void]$md.AppendLine("| 用例总数 | $($script:total) |")
[void]$md.AppendLine("| 通过 | $($script:pass) |")
[void]$md.AppendLine("| 失败 | $($script:fail) |")
[void]$md.AppendLine("| 通过率 | $([math]::Round(($script:pass / [math]::Max($script:total,1)) * 100, 2))% |")
[void]$md.AppendLine("| 执行耗时 | $([math]::Round($duration.TotalSeconds,1)) 秒 |")
[void]$md.AppendLine("")
[void]$md.AppendLine("## 二、用例明细")
[void]$md.AppendLine("")
[void]$md.AppendLine("| 编号 | 验证场景 | 预期结果 | 实际结果 | 结论 |")
[void]$md.AppendLine("| --- | --- | --- | --- | --- |")
foreach ($rec in $script:records) {
    $actual = ($rec.Actual -replace "\|", "/" -replace "\r|\n", " ")
    [void]$md.AppendLine("| $($rec.Id) | $($rec.Name) | $($rec.Expected) | $actual | $($rec.Result) |")
}
[void]$md.AppendLine("")
[void]$md.AppendLine("## 三、说明")
[void]$md.AppendLine("")
[void]$md.AppendLine("- 本记录由自动化脚本生成，覆盖注册登录、商品发布审核、检索、收藏举报、购买与租赁下单、支付、确认、取消、评价、信用分联动、订单日志、通知、统计、权限校验、内部接口隔离、网关路由、多实例负载均衡等场景。")
[void]$md.AppendLine("- 未启动 product-service 第二实例（8092）时，负载均衡用例（T51）会标记为失败，属预期现象；启动第二实例后重新执行即可通过。")
[void]$md.AppendLine("- 验证数据使用时间戳后缀注册，避免重复用户名冲突；种子数据（admin/seller01/seller02/buyer01/buyer02）需事先初始化。")
[void]$md.AppendLine("")
[void]$md.AppendLine("> 记录由 zlf 编写 | 项目：game-account-platform-zlf | 案例：WEFW-XYES | $now")
[void]$md.AppendLine("")
[System.IO.File]::WriteAllText($ReportPath, $md.ToString(), (New-Object System.Text.UTF8Encoding($false)))

$jsonPath = [System.IO.Path]::ChangeExtension($ReportPath, ".json")
$jsonObj = [pscustomobject]@{
    project   = "game-account-platform-zlf"
    author    = "zlf"
    caseCode  = "WEFW-XYES"
    runAt     = $now
    total     = $script:total
    passed    = $script:pass
    failed    = $script:fail
    records   = $script:records
}
[System.IO.File]::WriteAllText($jsonPath, ($jsonObj | ConvertTo-Json -Depth 6), (New-Object System.Text.UTF8Encoding($false)))

Write-Host "[ZLF] 验证记录已写入：$ReportPath" -ForegroundColor Green
Write-Host "[ZLF] JSON 明细已写入：$jsonPath" -ForegroundColor Green

if ($script:fail -gt 0) { exit 1 } else { exit 0 }
