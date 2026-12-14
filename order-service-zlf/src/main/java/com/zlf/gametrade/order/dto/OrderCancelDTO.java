package com.zlf.gametrade.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 取消订单请求对象。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "取消订单请求")
public class OrderCancelDTO {

    @Schema(description = "取消原因（不超过 200 字）", example = "买家临时改变购买计划")
    @Size(max = 200, message = "取消原因不能超过 200 字")
    private String cancelReason;
}
