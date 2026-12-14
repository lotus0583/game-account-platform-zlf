package com.zlf.gametrade.common.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 用户有效性校验结果（内部接口返回，zlf / WEFW-XYES）。
 *
 * @author zlf
 */
@Data
@Schema(description = "用户有效性校验结果")
public class UserValidateVO implements Serializable {

    @Schema(description = "用户编号", example = "2")
    private Long userId;

    @Schema(description = "用户名", example = "seller01")
    private String username;

    @Schema(description = "昵称", example = "王者账号卖家")
    private String nickname;

    @Schema(description = "角色", example = "USER")
    private String role;

    @Schema(description = "状态：1 正常 0 禁用", example = "1")
    private Integer status;

    @Schema(description = "信用分", example = "100")
    private Integer creditScore;

    @Schema(description = "是否有效（存在且未被禁用）", example = "true")
    private Boolean valid;
}
