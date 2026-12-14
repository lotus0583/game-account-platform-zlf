package com.zlf.gametrade.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 订单评价请求对象（仅买家、仅已完成订单、一单一评）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "订单评价请求")
public class OrderReviewDTO {

    @Schema(description = "评分 1~5", example = "5", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "评分不能为空")
    @Min(value = 1, message = "评分不能低于 1 分")
    @Max(value = 5, message = "评分不能高于 5 分")
    private Integer rating;

    @Schema(description = "评价内容（不超过 500 字）", example = "账号与描述一致，卖家配合换绑，交易顺利！")
    @Size(max = 500, message = "评价内容不能超过 500 字")
    private String content;

    @Schema(description = "是否匿名", example = "false")
    private Boolean anonymous;
}
