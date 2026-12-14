package com.zlf.gametrade.common.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 账号评分同步内部接口请求对象（zlf / WEFW-XYES）。
 *
 * @author zlf
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "账号评分同步请求")
public class AccountRatingDTO {

    @Schema(description = "评分 1~5", example = "5")
    @NotNull(message = "评分不能为空")
    @DecimalMin(value = "1.0", message = "评分不能低于 1")
    @DecimalMax(value = "5.0", message = "评分不能高于 5")
    private BigDecimal rating;

    @Schema(description = "关联订单编号")
    private String orderNo;
}
