package com.zlf.gametrade.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 订单详情视图对象（订单基础信息 + 操作日志 + 是否已评价）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "订单详情")
public class OrderDetailVO extends OrderVO {

    @Schema(description = "订单操作日志（按时间升序）")
    private List<OrderLogVO> logs;

    @Schema(description = "当前买家是否已评价该订单", example = "true")
    private Boolean reviewed;
}
