package com.zlf.gametrade.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建订单请求对象。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * <p>订单金额由服务端根据商品价格计算，客户端不允许提交金额。</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "创建订单请求")
public class OrderCreateDTO {

    @Schema(description = "账号商品编号", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "账号商品编号不能为空")
    private Long accountId;

    @Schema(description = "交易类型：SALE 购买 / RENT 租赁", example = "SALE", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "交易类型不能为空")
    private String tradeType;

    @Schema(description = "租赁天数（RENT 必填，1~365）", example = "3")
    private Integer rentDays;
}
