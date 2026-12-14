package com.zlf.gametrade.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用户统计视图对象（管理员看板）。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "用户统计数据")
public class UserStatisticsVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "用户总数", example = "5")
    private Long totalUsers;

    @Schema(description = "启用用户数", example = "5")
    private Long enabledUsers;

    @Schema(description = "禁用用户数", example = "0")
    private Long disabledUsers;

    @Schema(description = "管理员数量", example = "1")
    private Long adminCount;

    @Schema(description = "普通用户数量", example = "4")
    private Long userCount;

    @Schema(description = "今日注册用户数", example = "2")
    private Long todayRegistered;

    /**
     * 空统计数据（避免数据库无记录时返回 null 字段）。
     *
     * @return 全零统计对象
     */
    public static UserStatisticsVO empty() {
        return new UserStatisticsVO(0L, 0L, 0L, 0L, 0L, 0L);
    }
}
