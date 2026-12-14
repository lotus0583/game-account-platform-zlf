package com.zlf.gametrade.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户资料修改请求参数（仅更新传入的非空字段）。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "用户资料修改请求")
public class UserUpdateDTO {

    @Schema(description = "昵称（不超过 20 个字符）", example = "王者收藏家")
    @Size(max = 20, message = "昵称长度不能超过 20 个字符")
    private String nickname;

    @Schema(description = "手机号（11 位，可空）", example = "13900000001")
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Schema(description = "电子邮箱", example = "player01@zlf-game.com")
    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱长度不能超过 100 个字符")
    private String email;

    @Schema(description = "头像地址", example = "https://cdn.zlf-game.com/avatar/player01.png")
    @Size(max = 500, message = "头像地址长度不能超过 500 个字符")
    private String avatar;

    @Schema(description = "个人简介（不超过 255 个字符）", example = "喜欢收藏高段位王者荣耀账号")
    @Size(max = 255, message = "个人简介长度不能超过 255 个字符")
    private String bio;
}
