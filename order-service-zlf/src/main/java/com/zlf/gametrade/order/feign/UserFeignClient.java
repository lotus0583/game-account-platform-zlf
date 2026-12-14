package com.zlf.gametrade.order.feign;

import com.zlf.gametrade.common.api.dto.CreditAdjustDTO;
import com.zlf.gametrade.common.api.vo.UserValidateVO;
import com.zlf.gametrade.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 用户服务内部接口 Feign 客户端（订单服务调用用户服务）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * <p>场景一：下单时校验买家有效性与状态；场景二：评价后调整卖家信用分。</p>
 *
 * @author zlf
 */
@FeignClient(name = "user-service-zlf", path = "/internal-zlf/users")
public interface UserFeignClient {

    /**
     * 校验用户是否存在且未被禁用。
     *
     * @param id 用户编号
     * @return 用户校验结果
     */
    @GetMapping("/{id}/validate")
    Result<UserValidateVO> validate(@PathVariable("id") Long id);

    /**
     * 调整用户信用分（评价后 +2）。
     *
     * @param dto 信用分调整请求
     * @return 调整后的信用分
     */
    @PostMapping("/credit")
    Result<Integer> adjustCredit(@RequestBody CreditAdjustDTO dto);
}
