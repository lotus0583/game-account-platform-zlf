package com.zlf.gametrade.product.feign;

import com.zlf.gametrade.common.api.vo.UserValidateVO;
import com.zlf.gametrade.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 用户服务内部接口 Feign 客户端（商品服务）。
 *
 * <p>发布账号商品时校验卖家有效性：调用 {@code GET /internal-zlf/users/{id}/validate}，
 * 请求头自动携带 {@code X-Internal-Token}。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@FeignClient(name = "user-service-zlf", path = "/internal-zlf/users",
        configuration = FeignInternalAuthConfig.class)
public interface UserFeignClient {

    /**
     * 校验用户是否有效（存在且 status=1）。
     *
     * @param id 用户编号
     * @return 用户校验结果
     */
    @GetMapping("/{id}/validate")
    Result<UserValidateVO> validate(@PathVariable("id") Long id);
}
