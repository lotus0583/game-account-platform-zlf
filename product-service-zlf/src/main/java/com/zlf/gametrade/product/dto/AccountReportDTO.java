package com.zlf.gametrade.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 账号商品举报请求（登录用户）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "账号商品举报请求")
public class AccountReportDTO {

    @Schema(description = "举报类型：虚假信息 / 价格欺诈 / 违规账号 / 其他",
            example = "虚假信息", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "举报类型不能为空")
    @Size(max = 30, message = "举报类型长度不能超过 30")
    private String reportType;

    @Schema(description = "举报说明", example = "商品描述中的皮肤数量与实际截图不一致，请管理员核实。")
    @Size(max = 500, message = "举报说明长度不能超过 500")
    private String content;
}
