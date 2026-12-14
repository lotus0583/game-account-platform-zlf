package com.zlf.gametrade.product.controller;

import com.zlf.gametrade.common.api.dto.AccountRatingDTO;
import com.zlf.gametrade.common.api.dto.LockAccountDTO;
import com.zlf.gametrade.common.api.vo.AccountInternalVO;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.product.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 账号商品内部接口（供订单服务调用）。
 *
 * <p>路径统一以 {@code /internal-zlf/accounts} 为前缀，由公共模块 InternalTokenInterceptor 校验
 * {@code X-Internal-Token} 请求头；不对外暴露。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Tag(name = "06-商品服务内部接口", description = "供订单服务调用，必须携带 X-Internal-Token 请求头")
@RestController
@RequestMapping("/internal-zlf/accounts")
public class InternalAccountController {

    private static final Logger log = LoggerFactory.getLogger(InternalAccountController.class);

    private final AccountService accountService;

    /** 当前实例端口（负载均衡验证用） */
    private final String serverPort;

    public InternalAccountController(AccountService accountService,
                                     @Value("${server.port:8082}") String serverPort) {
        this.accountService = accountService;
        this.serverPort = serverPort;
    }

    @Operation(summary = "查询账号商品内部信息", description = "订单服务下单前查询商品价格/状态/交易类型")
    @GetMapping("/{id}")
    public Result<AccountInternalVO> get(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id) {
        return Result.ok(accountService.internalGet(id));
    }

    @Operation(summary = "锁定账号商品", description = "条件更新 WHERE id=? AND status='ON_SALE' AND deleted=0；返回 true 表示锁定成功")
    @PostMapping("/{id}/lock")
    public Result<Boolean> lock(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id,
            @Valid @RequestBody LockAccountDTO dto) {
        boolean success = accountService.lock(id, dto.getOrderNo());
        log.info("[ZLF-商品服务-实例:{}] 内部接口锁定 accountId={} orderNo={} success={}",
                serverPort, id, dto.getOrderNo(), success);
        return Result.ok(success);
    }

    @Operation(summary = "解锁账号商品", description = "仅释放属于该订单的锁定（WHERE id=? AND status='LOCKED' AND locked_order_no=?）")
    @PostMapping("/{id}/unlock")
    public Result<Boolean> unlock(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id,
            @Valid @RequestBody LockAccountDTO dto) {
        boolean success = accountService.unlock(id, dto.getOrderNo());
        log.info("[ZLF-商品服务-实例:{}] 内部接口解锁 accountId={} orderNo={} success={}",
                serverPort, id, dto.getOrderNo(), success);
        return Result.ok(success);
    }

    @Operation(summary = "确认账号商品售出", description = "仅该订单锁定可售出：置 SOLD 并清空 locked_order_no")
    @PostMapping("/{id}/sold")
    public Result<Boolean> sold(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id,
            @Valid @RequestBody LockAccountDTO dto) {
        boolean success = accountService.sold(id, dto.getOrderNo());
        log.info("[ZLF-商品服务-实例:{}] 内部接口售出 accountId={} orderNo={} success={}",
                serverPort, id, dto.getOrderNo(), success);
        return Result.ok(success);
    }

    @Operation(summary = "同步账号评分", description = "rating=(rating*rating_count+new)/(rating_count+1)，rating_count+1")
    @PostMapping("/{id}/rating")
    public Result<Void> rating(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id,
            @Valid @RequestBody AccountRatingDTO dto) {
        accountService.rating(id, dto);
        log.info("[ZLF-商品服务-实例:{}] 内部接口同步评分 accountId={} rating={}",
                serverPort, id, dto.getRating());
        return Result.ok();
    }
}
