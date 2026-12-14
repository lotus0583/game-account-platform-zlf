package com.zlf.gametrade.order.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zlf.gametrade.common.constant.CommonConstants;
import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.common.result.ResultCode;
import com.zlf.gametrade.order.converter.NotificationConverter;
import com.zlf.gametrade.order.entity.OrderNotificationZlf;
import com.zlf.gametrade.order.mapper.NotificationMapper;
import com.zlf.gametrade.order.service.NotificationService;
import com.zlf.gametrade.order.vo.NotificationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内通知业务实现。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private static final int DEFAULT_PAGE_NUM = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final NotificationMapper notificationMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendNotification(Long userId, String title, String content, String type, String orderNo) {
        if (userId == null) {
            log.warn("[ZLF-站内通知] 接收用户为空，忽略通知 type={} orderNo={}", type, orderNo);
            return;
        }
        OrderNotificationZlf notification = new OrderNotificationZlf();
        notification.setUserId(userId);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setType(type);
        notification.setOrderNo(orderNo);
        notification.setReadFlag(CommonConstants.NOTIFICATION_UNREAD);
        notification.setCreateTime(LocalDateTime.now());
        notificationMapper.insert(notification);
        log.info("[ZLF-站内通知] 已发送 userId={} type={} orderNo={}", userId, type, orderNo);
    }

    @Override
    public PageResult<NotificationVO> pageNotifications(Integer pageNum, Integer pageSize, Integer readFlag) {
        Long userId = UserContext.requireUserId();
        if (readFlag != null && readFlag != CommonConstants.NOTIFICATION_UNREAD
                && readFlag != CommonConstants.NOTIFICATION_READ) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "readFlag 仅支持 0（未读）/ 1（已读）");
        }
        int num = pageNum == null || pageNum < 1 ? DEFAULT_PAGE_NUM : pageNum;
        int size = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        PageHelper.startPage(num, size);
        List<OrderNotificationZlf> list = notificationMapper.selectPage(userId, readFlag);
        PageInfo<OrderNotificationZlf> pageInfo = new PageInfo<>(list);
        return PageResult.of(pageInfo.getList(), pageInfo.getTotal(), pageInfo.getPageNum(),
                pageInfo.getPageSize(), NotificationConverter::toVO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long id) {
        Long userId = UserContext.requireUserId();
        OrderNotificationZlf notification = id == null ? null : notificationMapper.selectById(id);
        if (notification == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "站内通知不存在");
        }
        if (!userId.equals(notification.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能操作本人的站内通知");
        }
        int rows = notificationMapper.updateRead(id, userId);
        log.info("[ZLF-站内通知] 标记已读 notificationId={} userId={} 更新行数={}", id, userId, rows);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markAllRead() {
        Long userId = UserContext.requireUserId();
        int rows = notificationMapper.updateAllRead(userId);
        log.info("[ZLF-站内通知] 全部标记已读 userId={} 更新行数={}", userId, rows);
        return rows;
    }
}
