package com.zlf.gametrade.common.context;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 当前登录用户信息（zlf / WEFW-XYES）。
 *
 * @author zlf
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser implements Serializable {

    /** 用户编号 */
    private Long userId;

    /** 用户名 */
    private String username;

    /** 昵称 */
    private String nickname;

    /** 角色：USER / ADMIN */
    private String role;

    /** 登录令牌 */
    private String token;

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }
}
