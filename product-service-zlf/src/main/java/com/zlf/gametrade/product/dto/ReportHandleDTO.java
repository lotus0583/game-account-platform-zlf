package com.zlf.gametrade.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 举报处理请求（管理员）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "举报处理请求")
public class ReportHandleDTO {

    @Schema(description = "处理说明", example = "已联系卖家核实，商品信息已修正，举报处理完成。",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "处理说明不能为空")
    @Size(max = 200, message = "处理说明长度不能超过 200")
    private String handleRemark;
}
