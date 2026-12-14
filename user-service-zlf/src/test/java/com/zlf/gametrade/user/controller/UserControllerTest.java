package com.zlf.gametrade.user.controller;

import com.zlf.gametrade.common.exception.GlobalExceptionHandler;
import com.zlf.gametrade.user.dto.UserRegisterDTO;
import com.zlf.gametrade.user.service.UserService;
import com.zlf.gametrade.user.vo.UserVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 用户接口测试（MockMvc 独立搭建，不启动 Spring 上下文）。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>使用 {@code MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler())}
 * 验证统一响应结构与参数校验异常处理，Service 使用 Mockito Mock。</p>
 *
 * @author zlf
 */
@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() throws Exception {
        // 独立搭建时需显式注入校验器，@Valid 才会触发 Jakarta Bean Validation
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    @DisplayName("接口测试-注册成功返回统一响应结构 code=200")
    void register_success() throws Exception {
        UserVO userVO = new UserVO();
        userVO.setId(10L);
        userVO.setUsername("player01");
        userVO.setNickname("新玩家");
        userVO.setRole("USER");
        userVO.setStatus(1);
        userVO.setStatusText("启用");
        userVO.setCreditScore(100);
        when(userService.register(any(UserRegisterDTO.class))).thenReturn(userVO);

        String body = """
                {"username":"player01","password":"123456","nickname":"新玩家",
                 "phone":"13900000001","email":"player01@zlf-game.com"}
                """;
        mockMvc.perform(post("/api/users-zlf/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("注册成功"))
                .andExpect(jsonPath("$.data.id").value(10))
                .andExpect(jsonPath("$.data.username").value("player01"))
                .andExpect(jsonPath("$.data.creditScore").value(100));
    }

    @Test
    @DisplayName("接口测试-注册参数校验失败返回 HTTP 400 与错误码 400")
    void register_invalidParams() throws Exception {
        // username 少于 4 位、password 少于 6 位、nickname 为空 => 触发 @Valid 校验失败
        String body = """
                {"username":"ab","password":"123","nickname":""}
                """;
        mockMvc.perform(post("/api/users-zlf/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
