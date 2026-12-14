package com.zlf.gametrade.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 模拟支付请求对象。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "模拟支付请求")
public class OrderPayDTO {

    @Schema(description = "支付方式：MOCK 模拟支付（默认）/ BALANCE 模拟余额", example = "MOCK")
    private String payMethod;
}
