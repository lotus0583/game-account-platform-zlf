package com.zlf.gametrade.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 账号商品审核请求（管理员）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "账号商品审核请求")
public class AccountAuditDTO {

    @Schema(description = "是否审核通过：true 通过（ON_SALE） / false 驳回（保持 WAIT_AUDIT，auditStatus=REJECT）",
            example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "审核结果不能为空")
    private Boolean pass;

    @Schema(description = "审核意见", example = "账号资料齐全，审核通过")
    @Size(max = 200, message = "审核意见长度不能超过 200")
    private String auditRemark;
}
