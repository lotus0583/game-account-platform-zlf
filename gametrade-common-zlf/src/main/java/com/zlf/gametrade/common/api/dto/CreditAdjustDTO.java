package com.zlf.gametrade.common.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户信用分调整内部接口请求对象（zlf / WEFW-XYES）。
 *
 * @author zlf
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "用户信用分调整请求")
public class CreditAdjustDTO {

    @Schema(description = "用户编号", example = "2")
    @NotNull(message = "用户编号不能为空")
    private Long userId;

    @Schema(description = "信用分变化值，可为负数", example = "2")
    @NotNull(message = "信用分变化值不能为空")
    private Integer delta;

    @Schema(description = "调整原因", example = "订单 ZG... 交易完成获得好评")
    private String reason;

    @Schema(description = "关联订单编号")
    private String orderNo;
}
