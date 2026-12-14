package com.zlf.gametrade.order.service;

import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.order.vo.NotificationVO;

/**
 * 站内通知业务接口。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface NotificationService {

    /**
     * 我的站内通知分页查询。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @param readFlag 是否已读（0 未读 / 1 已读，可空表示全部）
     */
    PageResult<NotificationVO> pageNotifications(Integer pageNum, Integer pageSize, Integer readFlag);

    /**
     * 标记单条通知已读（校验归属）。
     */
    void markRead(Long id);

    /**
     * 标记本人全部未读通知已读。
     *
     * @return 本次标记数量
     */
    int markAllRead();

    /**
     * 写入站内通知（订单状态变更时由订单业务调用）。
     */
    void sendNotification(Long userId, String title, String content, String type, String orderNo);
}
