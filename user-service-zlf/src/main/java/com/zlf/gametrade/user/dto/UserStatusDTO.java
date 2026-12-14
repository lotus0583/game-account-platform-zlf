package com.zlf.gametrade.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 管理员修改用户状态请求参数。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "用户状态修改请求")
public class UserStatusDTO {

    @Schema(description = "状态：1 启用 / 0 禁用", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "用户状态不能为空")
    @Min(value = 0, message = "用户状态只能为 0（禁用）或 1（启用）")
    @Max(value = 1, message = "用户状态只能为 0（禁用）或 1（启用）")
    private Integer status;
}
