package com.zlf.gametrade.product.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 账号举报实体（对应表 account_report_zlf，扩展功能）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
public class AccountReportZlf {

    /** 举报编号 */
    private Long id;

    /** 账号商品编号 */
    private Long accountId;

    /** 举报人用户编号 */
    private Long reporterId;

    /** 举报类型 */
    private String reportType;

    /** 举报说明 */
    private String content;

    /** 处理状态：PENDING 待处理 / HANDLED 已处理 */
    private String status;

    /** 处理说明 */
    private String handleRemark;

    /** 处理时间 */
    private LocalDateTime handledTime;

    /** 举报时间 */
    private LocalDateTime createTime;
}
