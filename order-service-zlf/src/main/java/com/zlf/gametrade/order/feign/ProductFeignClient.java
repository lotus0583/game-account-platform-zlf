package com.zlf.gametrade.order.feign;

import com.zlf.gametrade.common.api.dto.AccountRatingDTO;
import com.zlf.gametrade.common.api.dto.LockAccountDTO;
import com.zlf.gametrade.common.api.vo.AccountInternalVO;
import com.zlf.gametrade.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 商品服务内部接口 Feign 客户端（订单服务调用商品服务）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * <p>场景：下单前查询账号价格/状态；下单锁定；取消/租赁结束解锁；购买确认售出；评价后同步账号评分。</p>
 *
 * @author zlf
 */
@FeignClient(name = "product-service-zlf", path = "/internal-zlf/accounts")
public interface ProductFeignClient {

    /**
     * 查询账号商品内部信息（价格、状态、卖家等）。
     */
    @GetMapping("/{id}")
    Result<AccountInternalVO> getAccount(@PathVariable("id") Long id);

    /**
     * 锁定账号商品（ON_SALE -> LOCKED，条件更新）。
     *
     * @return true 锁定成功；false 已被锁定/售出
     */
    @PostMapping("/{id}/lock")
    Result<Boolean> lock(@PathVariable("id") Long id, @RequestBody LockAccountDTO dto);

    /**
     * 解锁账号商品（LOCKED -> ON_SALE，只释放属于该订单的锁定）。
     */
    @PostMapping("/{id}/unlock")
    Result<Boolean> unlock(@PathVariable("id") Long id, @RequestBody LockAccountDTO dto);

    /**
     * 确认账号商品售出（LOCKED -> SOLD）。
     */
    @PostMapping("/{id}/sold")
    Result<Boolean> sold(@PathVariable("id") Long id, @RequestBody LockAccountDTO dto);

    /**
     * 同步账号评分（评价后调用）。
     */
    @PostMapping("/{id}/rating")
    Result<Void> rating(@PathVariable("id") Long id, @RequestBody AccountRatingDTO dto);
}
