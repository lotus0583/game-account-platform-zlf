package com.zlf.gametrade.product.controller;

import com.zlf.gametrade.common.exception.GlobalExceptionHandler;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.product.dto.AccountQueryDTO;
import com.zlf.gametrade.product.service.AccountService;
import com.zlf.gametrade.product.service.FavoriteService;
import com.zlf.gametrade.product.service.ReportService;
import com.zlf.gametrade.product.vo.AccountListVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 账号商品 Controller 接口测试（MockMvc 独立搭建，不启动 Spring 上下文）。
 *
 * <p>验证公开检索接口的成功响应结构与参数校验失败的统一错误响应。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@ExtendWith(MockitoExtension.class)
class AccountControllerTest {

    @Mock
    private AccountService accountService;

    @Mock
    private FavoriteService favoriteService;

    @Mock
    private ReportService reportService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AccountController controller = new AccountController(accountService, favoriteService, reportService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("公开检索接口：成功返回统一响应与分页数据")
    void page_shouldReturnSuccessResult() throws Exception {
        AccountListVO vo = new AccountListVO();
        vo.setId(1L);
        vo.setListingNo("ZL20260104100100000001");
        vo.setSellerId(2L);
        vo.setSellerName("王者账号卖家");
        vo.setGameId(1L);
        vo.setGameName("王者荣耀");
        vo.setCategoryId(1L);
        vo.setCategoryName("MOBA 竞技");
        vo.setTitle("王者荣耀 V10 全英雄 208 皮肤 荣耀王者段位");
        vo.setTradeType("BOTH");
        vo.setSalePrice(new BigDecimal("2688.00"));
        vo.setStatus("ON_SALE");
        vo.setStatusText("在售");
        vo.setCreateTime(LocalDateTime.of(2026, 1, 4, 10, 1));
        PageResult<AccountListVO> page = new PageResult<>(1L, 1, 10, 1, List.of(vo));
        when(accountService.page(any(AccountQueryDTO.class))).thenReturn(page);

        mockMvc.perform(get("/api/accounts-zlf")
                        .param("pageNum", "1")
                        .param("pageSize", "10")
                        .param("sortBy", "latest")
                        .param("keyword", "王者"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("操作成功"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.pageNum").value(1))
                .andExpect(jsonPath("$.data.pageSize").value(10))
                .andExpect(jsonPath("$.data.list[0].id").value(1))
                .andExpect(jsonPath("$.data.list[0].status").value("ON_SALE"))
                .andExpect(jsonPath("$.data.list[0].statusText").value("在售"))
                .andExpect(jsonPath("$.data.list[0].sellerName").value("王者账号卖家"));
    }

    @Test
    @DisplayName("参数校验失败：路径参数类型不匹配返回 400 统一错误响应")
    void detail_withIllegalId_shouldReturnBadRequest() throws Exception {
        mockMvc.perform(get("/api/accounts-zlf/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").exists());
    }
}
