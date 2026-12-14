package com.zlf.gametrade.order.mapper;

import com.zlf.gametrade.order.entity.OrderNotificationZlf;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 站内通知 Mapper（order_notification_zlf）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Mapper
public interface NotificationMapper {

    /**
     * 新增通知。
     */
    int insert(OrderNotificationZlf notification);

    /**
     * 我的通知分页查询（PageHelper 分页）。
     *
     * @param userId   当前登录用户编号
     * @param readFlag 是否已读（0 未读 / 1 已读，可空表示全部）
     */
    List<OrderNotificationZlf> selectPage(@Param("userId") Long userId,
                                          @Param("readFlag") Integer readFlag);

    /**
     * 按主键查询通知（校验归属用）。
     */
    OrderNotificationZlf selectById(@Param("id") Long id);

    /**
     * 标记单条通知已读（限定本人，已读数据不重复更新）。
     *
     * @return 影响行数
     */
    int updateRead(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * 标记本人全部未读通知已读。
     *
     * @return 本次标记数量
     */
    int updateAllRead(@Param("userId") Long userId);
}
