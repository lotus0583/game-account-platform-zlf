package com.zlf.gametrade.order.controller;

import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.exception.GlobalExceptionHandler;
import com.zlf.gametrade.common.result.ResultCode;
import com.zlf.gametrade.order.dto.OrderCreateDTO;
import com.zlf.gametrade.order.service.OrderService;
import com.zlf.gametrade.order.vo.OrderVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 订单接口测试（MockMvc 独立搭建，Mock Service，不启动 Spring 上下文）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * <p>验证统一响应结构 {@code {code, message, data}} 与业务异常的 HTTP 状态码/错误码映射。</p>
 *
 * @author zlf
 */
@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock
    private OrderService orderService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderController(orderService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("创建订单接口返回统一响应结构")
    void createOrderShouldReturnUnifiedResult() throws Exception {
        OrderVO vo = new OrderVO();
        vo.setId(1L);
        vo.setOrderNo("ZG20260106100000000001");
        vo.setAmount(new BigDecimal("2688.00"));
        vo.setStatus("PENDING_PAYMENT");
        vo.setStatusText("待付款");
        when(orderService.createOrder(any(OrderCreateDTO.class))).thenReturn(vo);

        mockMvc.perform(post("/api/orders-zlf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\":1,\"tradeType\":\"SALE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("操作成功"))
                .andExpect(jsonPath("$.data.orderNo").value("ZG20260106100000000001"))
                .andExpect(jsonPath("$.data.amount").isNumber())
                .andExpect(jsonPath("$.data.statusText").value("待付款"));
    }

    @Test
    @DisplayName("创建订单业务异常返回统一错误结构与对应 HTTP 状态码")
    void createOrderBusinessExceptionShouldReturnUnifiedError() throws Exception {
        when(orderService.createOrder(any(OrderCreateDTO.class)))
                .thenThrow(new BusinessException(ResultCode.CANNOT_BUY_SELF));

        mockMvc.perform(post("/api/orders-zlf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\":1,\"tradeType\":\"SALE\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(3002))
                .andExpect(jsonPath("$.message").value("不能购买或租赁自己发布的账号"))
                .andExpect(jsonPath("$.data").isEmpty());
    }
}
