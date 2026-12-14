package com.zlf.gametrade.order.converter;

import com.zlf.gametrade.order.entity.OrderNotificationZlf;
import com.zlf.gametrade.order.vo.NotificationVO;

/**
 * 站内通知实体 -> 视图对象转换器。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public final class NotificationConverter {

    private NotificationConverter() {
    }

    /**
     * 通知实体 -> 通知 VO。
     */
    public static NotificationVO toVO(OrderNotificationZlf entity) {
        if (entity == null) {
            return null;
        }
        NotificationVO vo = new NotificationVO();
        vo.setId(entity.getId());
        vo.setTitle(entity.getTitle());
        vo.setContent(entity.getContent());
        vo.setType(entity.getType());
        vo.setOrderNo(entity.getOrderNo());
        vo.setReadFlag(entity.getReadFlag());
        vo.setCreateTime(entity.getCreateTime());
        return vo;
    }
}
