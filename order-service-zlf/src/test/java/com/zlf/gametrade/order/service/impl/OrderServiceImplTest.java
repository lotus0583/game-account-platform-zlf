package com.zlf.gametrade.order.service.impl;

import com.zlf.gametrade.common.api.dto.AccountRatingDTO;
import com.zlf.gametrade.common.api.dto.CreditAdjustDTO;
import com.zlf.gametrade.common.api.dto.LockAccountDTO;
import com.zlf.gametrade.common.api.vo.AccountInternalVO;
import com.zlf.gametrade.common.api.vo.UserValidateVO;
import com.zlf.gametrade.common.constant.CommonConstants;
import com.zlf.gametrade.common.context.LoginUser;
import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.common.result.ResultCode;
import com.zlf.gametrade.order.dto.OrderCancelDTO;
import com.zlf.gametrade.order.dto.OrderCreateDTO;
import com.zlf.gametrade.order.dto.OrderReviewDTO;
import com.zlf.gametrade.order.entity.OrderOperationLogZlf;
import com.zlf.gametrade.order.entity.TradeOrderZlf;
import com.zlf.gametrade.order.entity.TradeReviewZlf;
import com.zlf.gametrade.order.feign.ProductFeignClient;
import com.zlf.gametrade.order.feign.UserFeignClient;
import com.zlf.gametrade.order.mapper.OrderMapper;
import com.zlf.gametrade.order.mapper.OrderOperationLogMapper;
import com.zlf.gametrade.order.mapper.TradeReviewMapper;
import com.zlf.gametrade.order.service.NotificationService;
import com.zlf.gametrade.order.vo.OrderVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单服务单元测试（Mockito，不启动 Spring 上下文、不连接数据库与服务注册中心）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * <p>覆盖：购买/租赁金额计算、自我购买、非在售、锁定失败、保存失败解锁补偿、
 * 支付、取消解锁、重复取消、确认交易售出、评价信用分与评分同步、禁用买家拦截、重复评价。</p>
 *
 * @author zlf
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    private static final Long BUYER_ID = 4L;
    private static final Long SELLER_ID = 2L;
    private static final Long OTHER_USER_ID = 9L;
    private static final Long ACCOUNT_ID = 1L;
    private static final Long ORDER_ID = 10L;
    private static final String ORDER_NO = "ZG20260106100000000001";

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private TradeReviewMapper tradeReviewMapper;

    @Mock
    private OrderOperationLogMapper orderOperationLogMapper;

    @Mock
    private NotificationService notificationService;

    @Mock
    private UserFeignClient userFeignClient;

    @Mock
    private ProductFeignClient productFeignClient;

    @InjectMocks
    private OrderServiceImpl orderService;

    @BeforeEach
    void setUp() {
        UserContext.set(new LoginUser(BUYER_ID, "buyer01", "买家一号", "USER", "test-token"));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    /* ==================== 创建订单 ==================== */

    @Test
    @DisplayName("购买在售账号成功：金额=出售价，先锁定后落库并写日志/通知")
    void createSaleOrderShouldSucceedWithSalePrice() {
        when(userFeignClient.validate(BUYER_ID)).thenReturn(Result.ok(buyer(1)));
        when(productFeignClient.getAccount(ACCOUNT_ID)).thenReturn(Result.ok(account("BOTH", "ON_SALE")));
        when(productFeignClient.lock(eq(ACCOUNT_ID), any(LockAccountDTO.class))).thenReturn(Result.ok(true));
        when(orderMapper.insert(any(TradeOrderZlf.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, TradeOrderZlf.class).setId(ORDER_ID);
            return 1;
        });

        OrderVO vo = orderService.createOrder(saleOrderDTO());

        assertThat(vo.getAmount()).isEqualByComparingTo("2688.00");
        assertThat(vo.getUnitPrice()).isEqualByComparingTo("2688.00");
        assertThat(vo.getDeposit()).isEqualByComparingTo("0.00");
        assertThat(vo.getRentDays()).isZero();
        assertThat(vo.getStatus()).isEqualTo(CommonConstants.ORDER_STATUS_PENDING_PAYMENT);
        assertThat(vo.getStatusText()).isEqualTo("待付款");
        assertThat(vo.getTradeType()).isEqualTo("SALE");
        assertThat(vo.getTradeTypeText()).isEqualTo("购买");

        ArgumentCaptor<TradeOrderZlf> orderCaptor = ArgumentCaptor.forClass(TradeOrderZlf.class);
        verify(orderMapper).insert(orderCaptor.capture());
        TradeOrderZlf saved = orderCaptor.getValue();
        assertThat(saved.getOrderNo()).startsWith("ZG");
        assertThat(saved.getBuyerId()).isEqualTo(BUYER_ID);
        assertThat(saved.getSellerId()).isEqualTo(SELLER_ID);
        assertThat(saved.getAmount()).isEqualByComparingTo("2688.00");
        verify(productFeignClient).lock(eq(ACCOUNT_ID),
                org.mockito.ArgumentMatchers.argThat(dto -> saved.getOrderNo().equals(dto.getOrderNo())));
        verify(orderOperationLogMapper).insert(org.mockito.ArgumentMatchers.argThat(log ->
                "CREATE".equals(log.getAction())
                        && "PENDING_PAYMENT".equals(log.getAfterStatus())
                        && saved.getOrderNo().equals(log.getOrderNo())));
        verify(notificationService).sendNotification(eq(SELLER_ID), anyString(), anyString(),
                eq("ORDER_CREATED"), eq(saved.getOrderNo()));
    }

    @Test
    @DisplayName("租赁金额=日租价×天数+押金，押金与租赁日期正确")
    void createRentOrderShouldCalculateAmount() {
        when(userFeignClient.validate(BUYER_ID)).thenReturn(Result.ok(buyer(1)));
        when(productFeignClient.getAccount(ACCOUNT_ID)).thenReturn(Result.ok(account("BOTH", "ON_SALE")));
        when(productFeignClient.lock(eq(ACCOUNT_ID), any(LockAccountDTO.class))).thenReturn(Result.ok(true));
        when(orderMapper.insert(any(TradeOrderZlf.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, TradeOrderZlf.class).setId(ORDER_ID);
            return 1;
        });

        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setAccountId(ACCOUNT_ID);
        dto.setTradeType("RENT");
        dto.setRentDays(3);

        OrderVO vo = orderService.createOrder(dto);

        // 58.00 × 3 + 200.00 = 374.00
        assertThat(vo.getAmount()).isEqualByComparingTo("374.00");
        assertThat(vo.getUnitPrice()).isEqualByComparingTo("58.00");
        assertThat(vo.getDeposit()).isEqualByComparingTo("200.00");
        assertThat(vo.getRentDays()).isEqualTo(3);
        assertThat(vo.getTradeTypeText()).isEqualTo("租赁");

        ArgumentCaptor<TradeOrderZlf> orderCaptor = ArgumentCaptor.forClass(TradeOrderZlf.class);
        verify(orderMapper).insert(orderCaptor.capture());
        TradeOrderZlf saved = orderCaptor.getValue();
        assertThat(saved.getRentStartDate()).isNotNull();
        assertThat(saved.getRentEndDate()).isEqualTo(saved.getRentStartDate().plusDays(3));
    }

    @Test
    @DisplayName("不能购买自己发布的账号：抛 CANNOT_BUY_SELF(3002)")
    void createOrderShouldRejectSelfPurchase() {
        AccountInternalVO ownAccount = account("BOTH", "ON_SALE");
        ownAccount.setSellerId(BUYER_ID);
        when(userFeignClient.validate(BUYER_ID)).thenReturn(Result.ok(buyer(1)));
        when(productFeignClient.getAccount(ACCOUNT_ID)).thenReturn(Result.ok(ownAccount));

        assertThatThrownBy(() -> orderService.createOrder(saleOrderDTO()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getCode()).isEqualTo(ResultCode.CANNOT_BUY_SELF.getCode()));
        verify(productFeignClient, never()).lock(any(), any());
        verify(orderMapper, never()).insert(any(TradeOrderZlf.class));
    }

    @Test
    @DisplayName("账号不在售无法下单：抛 ACCOUNT_NOT_ON_SALE(3003)")
    void createOrderShouldRejectAccountNotOnSale() {
        when(userFeignClient.validate(BUYER_ID)).thenReturn(Result.ok(buyer(1)));
        when(productFeignClient.getAccount(ACCOUNT_ID)).thenReturn(Result.ok(account("BOTH", "LOCKED")));

        assertThatThrownBy(() -> orderService.createOrder(saleOrderDTO()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getCode()).isEqualTo(ResultCode.ACCOUNT_NOT_ON_SALE.getCode()));
        verify(productFeignClient, never()).lock(any(), any());
        verify(orderMapper, never()).insert(any(TradeOrderZlf.class));
    }

    @Test
    @DisplayName("商品锁定失败（返回 false）不下单：抛 ACCOUNT_LOCKED_OR_SOLD(2007)")
    void createOrderShouldNotPersistWhenLockFailed() {
        when(userFeignClient.validate(BUYER_ID)).thenReturn(Result.ok(buyer(1)));
        when(productFeignClient.getAccount(ACCOUNT_ID)).thenReturn(Result.ok(account("SALE", "ON_SALE")));
        when(productFeignClient.lock(eq(ACCOUNT_ID), any(LockAccountDTO.class))).thenReturn(Result.ok(false));

        assertThatThrownBy(() -> orderService.createOrder(saleOrderDTO()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getCode()).isEqualTo(ResultCode.ACCOUNT_LOCKED_OR_SOLD.getCode()));
        verify(orderMapper, never()).insert(any(TradeOrderZlf.class));
        verify(notificationService, never()).sendNotification(any(), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("锁定成功但订单保存异常：调用商品服务解锁补偿并记录 COMPENSATE 日志")
    void createOrderShouldCompensateUnlockWhenSaveFails() {
        when(userFeignClient.validate(BUYER_ID)).thenReturn(Result.ok(buyer(1)));
        when(productFeignClient.getAccount(ACCOUNT_ID)).thenReturn(Result.ok(account("SALE", "ON_SALE")));
        when(productFeignClient.lock(eq(ACCOUNT_ID), any(LockAccountDTO.class))).thenReturn(Result.ok(true));
        when(orderMapper.insert(any(TradeOrderZlf.class))).thenThrow(new RuntimeException("模拟数据库写入失败"));
        when(productFeignClient.unlock(eq(ACCOUNT_ID), any(LockAccountDTO.class))).thenReturn(Result.ok(true));

        assertThatThrownBy(() -> orderService.createOrder(saleOrderDTO()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getCode()).isEqualTo(ResultCode.INTERNAL_ERROR.getCode()));

        verify(productFeignClient).unlock(eq(ACCOUNT_ID), any(LockAccountDTO.class));
        verify(orderOperationLogMapper).insert(org.mockito.ArgumentMatchers.argThat(log ->
                "COMPENSATE".equals(log.getAction())));
    }

    @Test
    @DisplayName("买家被禁用不能下单：抛 USER_DISABLED(1004)")
    void createOrderShouldRejectDisabledBuyer() {
        when(userFeignClient.validate(BUYER_ID)).thenReturn(Result.ok(buyer(0)));

        assertThatThrownBy(() -> orderService.createOrder(saleOrderDTO()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getCode()).isEqualTo(ResultCode.USER_DISABLED.getCode()));
        verify(productFeignClient, never()).getAccount(any());
        verify(orderMapper, never()).insert(any(TradeOrderZlf.class));
    }

    /* ==================== 支付 / 取消 / 确认 ==================== */

    @Test
    @DisplayName("模拟支付成功：PENDING_PAYMENT -> PAID 并写日志与通知")
    void payOrderShouldMarkPaid() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order("PENDING_PAYMENT", "SALE"));
        when(orderMapper.updatePayInfo(eq(ORDER_ID), eq(CommonConstants.ORDER_STATUS_PAID), anyString(), any()))
                .thenReturn(1);

        orderService.payOrder(ORDER_ID, null);

        verify(orderMapper).updatePayInfo(eq(ORDER_ID), eq(CommonConstants.ORDER_STATUS_PAID), eq("MOCK"), any());
        verify(orderOperationLogMapper).insert(org.mockito.ArgumentMatchers.argThat(log ->
                "PAY".equals(log.getAction())
                        && "PENDING_PAYMENT".equals(log.getBeforeStatus())
                        && "PAID".equals(log.getAfterStatus())));
        verify(notificationService).sendNotification(eq(SELLER_ID), anyString(), anyString(),
                eq("ORDER_PAID"), eq(ORDER_NO));
    }

    @Test
    @DisplayName("取消订单：调用商品服务解锁并置为 CANCELLED")
    void cancelOrderShouldUnlockAndCancel() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order("PENDING_PAYMENT", "SALE"));
        when(productFeignClient.unlock(eq(ACCOUNT_ID), any(LockAccountDTO.class))).thenReturn(Result.ok(true));
        when(orderMapper.updateCancelInfo(eq(ORDER_ID), eq(CommonConstants.ORDER_STATUS_CANCELLED), anyString()))
                .thenReturn(1);
        OrderCancelDTO dto = new OrderCancelDTO();
        dto.setCancelReason("买家临时改变购买计划");

        orderService.cancelOrder(ORDER_ID, dto);

        verify(productFeignClient).unlock(eq(ACCOUNT_ID),
                org.mockito.ArgumentMatchers.argThat(lock -> ORDER_NO.equals(lock.getOrderNo())));
        verify(orderMapper).updateCancelInfo(eq(ORDER_ID),
                eq(CommonConstants.ORDER_STATUS_CANCELLED), eq("买家临时改变购买计划"));
        verify(orderOperationLogMapper).insert(org.mockito.ArgumentMatchers.argThat(log ->
                "CANCEL".equals(log.getAction()) && "CANCELLED".equals(log.getAfterStatus())));
        verify(notificationService).sendNotification(eq(SELLER_ID), anyString(), anyString(),
                eq("ORDER_CANCELLED"), eq(ORDER_NO));
    }

    @Test
    @DisplayName("重复取消已取消订单：抛 ORDER_STATUS_ILLEGAL(3004) 且不再调用解锁")
    void cancelOrderShouldRejectIllegalStatus() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order("CANCELLED", "SALE"));

        assertThatThrownBy(() -> orderService.cancelOrder(ORDER_ID, new OrderCancelDTO()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getCode()).isEqualTo(ResultCode.ORDER_STATUS_ILLEGAL.getCode()));
        verify(productFeignClient, never()).unlock(any(), any());
        verify(orderMapper, never()).updateCancelInfo(any(), anyString(), anyString());
    }

    @Test
    @DisplayName("确认交易（SALE）：调用商品服务 sold，订单置为 COMPLETED")
    void confirmSaleOrderShouldCallSold() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order("PAID", "SALE"));
        when(productFeignClient.sold(eq(ACCOUNT_ID), any(LockAccountDTO.class))).thenReturn(Result.ok(true));
        when(orderMapper.updateFinishInfo(eq(ORDER_ID), eq(CommonConstants.ORDER_STATUS_COMPLETED),
                any(LocalDateTime.class), any(LocalDateTime.class), anyString())).thenReturn(1);

        orderService.confirmOrder(ORDER_ID);

        verify(productFeignClient).sold(eq(ACCOUNT_ID),
                org.mockito.ArgumentMatchers.argThat(lock -> ORDER_NO.equals(lock.getOrderNo())));
        verify(orderMapper).updateFinishInfo(eq(ORDER_ID),
                eq(CommonConstants.ORDER_STATUS_COMPLETED), any(LocalDateTime.class),
                any(LocalDateTime.class), eq("MOCK"));
        verify(orderOperationLogMapper).insert(org.mockito.ArgumentMatchers.argThat(log ->
                "CONFIRM".equals(log.getAction()) && "COMPLETED".equals(log.getAfterStatus())));
        verify(notificationService).sendNotification(eq(SELLER_ID), anyString(), anyString(),
                eq("ORDER_COMPLETED"), eq(ORDER_NO));
    }

    /* ==================== 评价 ==================== */

    @Test
    @DisplayName("评价成功：+2 卖家信用分并同步账号评分，写日志与通知")
    void reviewOrderShouldAdjustCreditAndRating() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order("COMPLETED", "SALE"));
        when(tradeReviewMapper.selectByOrderNo(ORDER_NO)).thenReturn(null);
        when(tradeReviewMapper.insert(any(TradeReviewZlf.class))).thenReturn(1);
        when(userFeignClient.adjustCredit(any(CreditAdjustDTO.class))).thenReturn(Result.ok(102));
        when(productFeignClient.rating(eq(ACCOUNT_ID), any(AccountRatingDTO.class))).thenReturn(Result.<Void>ok());
        OrderReviewDTO dto = new OrderReviewDTO();
        dto.setRating(5);
        dto.setContent("账号与描述一致，交易顺利");
        dto.setAnonymous(false);

        orderService.reviewOrder(ORDER_ID, dto);

        ArgumentCaptor<CreditAdjustDTO> creditCaptor = ArgumentCaptor.forClass(CreditAdjustDTO.class);
        verify(userFeignClient).adjustCredit(creditCaptor.capture());
        assertThat(creditCaptor.getValue().getUserId()).isEqualTo(SELLER_ID);
        assertThat(creditCaptor.getValue().getDelta()).isEqualTo(2);
        assertThat(creditCaptor.getValue().getOrderNo()).isEqualTo(ORDER_NO);

        ArgumentCaptor<AccountRatingDTO> ratingCaptor = ArgumentCaptor.forClass(AccountRatingDTO.class);
        verify(productFeignClient).rating(eq(ACCOUNT_ID), ratingCaptor.capture());
        assertThat(ratingCaptor.getValue().getRating()).isEqualByComparingTo("5");
        assertThat(ratingCaptor.getValue().getOrderNo()).isEqualTo(ORDER_NO);

        ArgumentCaptor<TradeReviewZlf> reviewCaptor = ArgumentCaptor.forClass(TradeReviewZlf.class);
        verify(tradeReviewMapper).insert(reviewCaptor.capture());
        assertThat(reviewCaptor.getValue().getReviewerId()).isEqualTo(BUYER_ID);
        assertThat(reviewCaptor.getValue().getTargetUserId()).isEqualTo(SELLER_ID);
        assertThat(reviewCaptor.getValue().getRating()).isEqualTo(5);
        verify(orderOperationLogMapper).insert(org.mockito.ArgumentMatchers.argThat(log ->
                "REVIEW".equals(log.getAction())));
        verify(notificationService).sendNotification(eq(SELLER_ID), anyString(), anyString(),
                eq("REVIEW"), eq(ORDER_NO));
    }

    @Test
    @DisplayName("重复评价：抛 ORDER_ALREADY_REVIEWED(3005) 且不再写评价")
    void reviewOrderShouldRejectDuplicateReview() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order("COMPLETED", "SALE"));
        when(tradeReviewMapper.selectByOrderNo(ORDER_NO)).thenReturn(new TradeReviewZlf());
        OrderReviewDTO dto = new OrderReviewDTO();
        dto.setRating(5);

        assertThatThrownBy(() -> orderService.reviewOrder(ORDER_ID, dto))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getCode()).isEqualTo(ResultCode.ORDER_ALREADY_REVIEWED.getCode()));
        verify(tradeReviewMapper, never()).insert(any(TradeReviewZlf.class));
    }

    /* ==================== 测试数据构造 ==================== */

    private UserValidateVO buyer(int status) {
        UserValidateVO vo = new UserValidateVO();
        vo.setUserId(BUYER_ID);
        vo.setUsername("buyer01");
        vo.setNickname("买家一号");
        vo.setRole("USER");
        vo.setStatus(status);
        vo.setValid(status == CommonConstants.USER_STATUS_ENABLED);
        vo.setCreditScore(100);
        return vo;
    }

    private AccountInternalVO account(String tradeType, String status) {
        AccountInternalVO account = new AccountInternalVO();
        account.setId(ACCOUNT_ID);
        account.setListingNo("ZL20260101120000000001");
        account.setTitle("王者荣耀 V10 全英雄 200皮肤 安卓QQ区");
        account.setGameName("王者荣耀");
        account.setSellerId(SELLER_ID);
        account.setSellerName("seller01");
        account.setTradeType(tradeType);
        account.setSalePrice(new BigDecimal("2688.00"));
        account.setRentPrice(new BigDecimal("58.00"));
        account.setDeposit(new BigDecimal("200.00"));
        account.setStatus(status);
        account.setAuditStatus("PASS");
        return account;
    }

    private OrderCreateDTO saleOrderDTO() {
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setAccountId(ACCOUNT_ID);
        dto.setTradeType("SALE");
        return dto;
    }

    private TradeOrderZlf order(String status, String tradeType) {
        TradeOrderZlf order = new TradeOrderZlf();
        order.setId(ORDER_ID);
        order.setOrderNo(ORDER_NO);
        order.setBuyerId(BUYER_ID);
        order.setSellerId(SELLER_ID);
        order.setAccountId(ACCOUNT_ID);
        order.setAccountTitle("王者荣耀 V10 全英雄 200皮肤 安卓QQ区");
        order.setGameName("王者荣耀");
        order.setTradeType(tradeType);
        order.setRentDays(0);
        order.setUnitPrice(new BigDecimal("2688.00"));
        order.setDeposit(new BigDecimal("0.00"));
        order.setAmount(new BigDecimal("2688.00"));
        order.setStatus(status);
        order.setBuyerName("buyer01");
        order.setSellerName("seller01");
        order.setCreateTime(LocalDateTime.now());
        return order;
    }
}
