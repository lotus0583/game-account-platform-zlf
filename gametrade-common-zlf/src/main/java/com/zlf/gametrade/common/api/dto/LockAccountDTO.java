package com.zlf.gametrade.common.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 账号锁定/解锁/售出内部接口请求对象（zlf / WEFW-XYES）。
 *
 * @author zlf
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "账号状态内部操作请求")
public class LockAccountDTO {

    @Schema(description = "订单编号", example = "ZG20260101120000000001")
    @NotBlank(message = "订单编号不能为空")
    private String orderNo;
}
