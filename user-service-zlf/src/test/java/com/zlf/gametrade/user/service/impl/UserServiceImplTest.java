package com.zlf.gametrade.user.service.impl;

import com.zlf.gametrade.common.api.dto.CreditAdjustDTO;
import com.zlf.gametrade.common.auth.JwtUtils;
import com.zlf.gametrade.common.constant.CommonConstants;
import com.zlf.gametrade.common.context.LoginUser;
import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.ResultCode;
import com.zlf.gametrade.user.dto.PasswordUpdateDTO;
import com.zlf.gametrade.user.dto.UserLoginDTO;
import com.zlf.gametrade.user.dto.UserRegisterDTO;
import com.zlf.gametrade.user.dto.UserStatusDTO;
import com.zlf.gametrade.user.entity.SysUserZlf;
import com.zlf.gametrade.user.mapper.UserMapper;
import com.zlf.gametrade.user.service.UserLoginLogService;
import com.zlf.gametrade.user.vo.UserLoginVO;
import com.zlf.gametrade.user.vo.UserPublicVO;
import com.zlf.gametrade.user.vo.UserStatusVO;
import com.zlf.gametrade.user.vo.UserVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户服务业务层单元测试（JUnit 5 + Mockito，不启动 Spring 上下文、不依赖数据库）。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>覆盖：合法注册、重复用户名注册、错误密码登录、禁用用户登录、用户不存在登录、
 * 查询 VO 不含敏感字段、信用分调整（上限/下限/用户不存在）、改密码原密码错误/成功、
 * 管理员不能禁用自己、用户状态公开查询。</p>
 *
 * @author zlf
 */
@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private UserLoginLogService userLoginLogService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtils jwtUtils;

    @InjectMocks
    private UserServiceImpl userService;

    @AfterEach
    void clearUserContext() {
        UserContext.clear();
    }

    /* ============================ 注册 ============================ */

    @Test
    @DisplayName("注册-合法注册成功：密码 BCrypt 加密，默认 USER/启用/信用分 100")
    void register_success() {
        UserRegisterDTO dto = buildRegisterDTO("player01", "123456", "新玩家", "13900000001");
        when(userMapper.selectByUsername("player01")).thenReturn(null);
        when(userMapper.countByPhone("13900000001", null)).thenReturn(0);
        when(passwordEncoder.encode("123456")).thenReturn("$2a$10$encodedHash");
        when(userMapper.insert(any(SysUserZlf.class))).thenAnswer(invocation -> {
            SysUserZlf saved = invocation.getArgument(0);
            saved.setId(10L);
            return 1;
        });

        UserVO vo = userService.register(dto);

        assertThat(vo.getId()).isEqualTo(10L);
        assertThat(vo.getUsername()).isEqualTo("player01");
        assertThat(vo.getRole()).isEqualTo(CommonConstants.ROLE_USER);
        assertThat(vo.getStatus()).isEqualTo(CommonConstants.USER_STATUS_ENABLED);
        assertThat(vo.getStatusText()).isEqualTo("启用");
        assertThat(vo.getCreditScore()).isEqualTo(100);
        ArgumentCaptor<SysUserZlf> captor = ArgumentCaptor.forClass(SysUserZlf.class);
        verify(userMapper).insert(captor.capture());
        assertThat(captor.getValue().getPassword())
                .as("注册入库的密码必须是 BCrypt 哈希而不是明文")
                .isEqualTo("$2a$10$encodedHash")
                .isNotEqualTo("123456");
    }

    @Test
    @DisplayName("注册-用户名已存在抛出 USERNAME_EXISTS(1001)")
    void register_duplicateUsername_shouldThrow() {
        UserRegisterDTO dto = buildRegisterDTO("player01", "123456", "新玩家", "13900000001");
        when(userMapper.selectByUsername("player01"))
                .thenReturn(buildUser(1L, "player01", "管理员", CommonConstants.ROLE_ADMIN, 1, 100));

        assertThatThrownBy(() -> userService.register(dto))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ResultCode.USERNAME_EXISTS.getCode()));
        verify(userMapper, never()).insert(any(SysUserZlf.class));
    }

    @Test
    @DisplayName("注册-手机号已被占用时注册失败")
    void register_duplicatePhone_shouldThrow() {
        UserRegisterDTO dto = buildRegisterDTO("player02", "123456", "新玩家二号", "13900000001");
        when(userMapper.selectByUsername("player02")).thenReturn(null);
        when(userMapper.countByPhone("13900000001", null)).thenReturn(1);

        assertThatThrownBy(() -> userService.register(dto))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("手机号");
        verify(userMapper, never()).insert(any(SysUserZlf.class));
    }

    /* ============================ 登录 ============================ */

    @Test
    @DisplayName("登录-登录成功签发 JWT 并记录成功日志")
    void login_success() {
        UserLoginDTO dto = buildLoginDTO("buyer01", "123456");
        SysUserZlf user = buildUser(4L, "buyer01", "王者收藏家", CommonConstants.ROLE_USER, 1, 100);
        when(userMapper.selectByUsername("buyer01")).thenReturn(user);
        when(passwordEncoder.matches("123456", user.getPassword())).thenReturn(true);
        when(jwtUtils.createToken(4L, "buyer01", "王者收藏家", CommonConstants.ROLE_USER)).thenReturn("jwt-token-zlf");
        when(jwtUtils.getExpireMinutes()).thenReturn(120L);

        UserLoginVO vo = userService.login(dto);

        assertThat(vo.getToken()).isEqualTo("jwt-token-zlf");
        assertThat(vo.getTokenType()).isEqualTo("Bearer");
        assertThat(vo.getExpireMinutes()).isEqualTo(120L);
        assertThat(vo.getUser().getUsername()).isEqualTo("buyer01");
        verify(userLoginLogService).recordLoginLog(eq(4L), eq("buyer01"), eq(true), isNull());
    }

    @Test
    @DisplayName("登录-密码错误抛出 LOGIN_FAILED(1003) 并记录失败日志")
    void login_wrongPassword_shouldThrow() {
        UserLoginDTO dto = buildLoginDTO("buyer01", "wrongPassword");
        SysUserZlf user = buildUser(4L, "buyer01", "王者收藏家", CommonConstants.ROLE_USER, 1, 100);
        when(userMapper.selectByUsername("buyer01")).thenReturn(user);
        when(passwordEncoder.matches("wrongPassword", user.getPassword())).thenReturn(false);

        assertThatThrownBy(() -> userService.login(dto))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ResultCode.LOGIN_FAILED.getCode()));
        verify(userLoginLogService).recordLoginLog(eq(4L), eq("buyer01"), eq(false), contains("密码"));
    }

    @Test
    @DisplayName("登录-用户已被禁用抛出 USER_DISABLED(1004)")
    void login_disabledUser_shouldThrow() {
        UserLoginDTO dto = buildLoginDTO("buyer01", "123456");
        SysUserZlf user = buildUser(4L, "buyer01", "王者收藏家", CommonConstants.ROLE_USER, 0, 100);
        when(userMapper.selectByUsername("buyer01")).thenReturn(user);
        when(passwordEncoder.matches("123456", user.getPassword())).thenReturn(true);

        assertThatThrownBy(() -> userService.login(dto))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ResultCode.USER_DISABLED.getCode()));
        verify(userLoginLogService).recordLoginLog(eq(4L), eq("buyer01"), eq(false), contains("禁用"));
    }

    @Test
    @DisplayName("登录-用户不存在抛出 LOGIN_FAILED(1003)，失败日志 user_id 为空")
    void login_userNotFound_shouldThrow() {
        UserLoginDTO dto = buildLoginDTO("ghost", "123456");
        when(userMapper.selectByUsername("ghost")).thenReturn(null);

        assertThatThrownBy(() -> userService.login(dto))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ResultCode.LOGIN_FAILED.getCode()));
        verify(userLoginLogService).recordLoginLog(isNull(), eq("ghost"), eq(false), contains("不存在"));
    }

    /* ============================ VO 敏感字段过滤 ============================ */

    @Test
    @DisplayName("查询-UserVO/UserPublicVO 均不含密码字段，公开 VO 不含用户名/手机号/邮箱")
    void queryVo_shouldNotExposeSensitiveFields() {
        SysUserZlf user = buildUser(2L, "seller01", "王者账号卖家", CommonConstants.ROLE_USER, 1, 98);
        when(userMapper.selectById(2L)).thenReturn(user);

        Set<String> userVoFields = fieldNames(UserVO.class);
        assertThat(userVoFields).doesNotContain("password");

        UserPublicVO publicVO = userService.getPublicUser(2L);
        assertThat(publicVO.getId()).isEqualTo(2L);
        assertThat(publicVO.getNickname()).isEqualTo("王者账号卖家");
        assertThat(publicVO.getCreditScore()).isEqualTo(98);
        assertThat(publicVO.getStatusText()).isEqualTo("启用");
        Set<String> publicVoFields = fieldNames(UserPublicVO.class);
        assertThat(publicVoFields).doesNotContain("username", "phone", "email", "password");
    }

    /* ============================ 信用分 ============================ */

    @Test
    @DisplayName("信用分-加分超过上限时限制为 200")
    void adjustCredit_overUpperBound_clampTo200() {
        SysUserZlf user = buildUser(2L, "seller01", "王者账号卖家", CommonConstants.ROLE_USER, 1, 198);
        when(userMapper.selectById(2L)).thenReturn(user);
        CreditAdjustDTO dto = new CreditAdjustDTO(2L, 10, "订单评价获得好评", "ZG202601010000000001");

        Integer score = userService.adjustCredit(dto);

        assertThat(score).isEqualTo(200);
        verify(userMapper).updateCreditScore(2L, 200);
    }

    @Test
    @DisplayName("信用分-扣分超过下限时限制为 0")
    void adjustCredit_belowLowerBound_clampToZero() {
        SysUserZlf user = buildUser(3L, "seller02", "手游出租小屋", CommonConstants.ROLE_USER, 1, 5);
        when(userMapper.selectById(3L)).thenReturn(user);
        CreditAdjustDTO dto = new CreditAdjustDTO(3L, -50, "违规处罚", null);

        Integer score = userService.adjustCredit(dto);

        assertThat(score).isEqualTo(0);
        verify(userMapper).updateCreditScore(3L, 0);
    }

    @Test
    @DisplayName("信用分-用户不存在抛出 USER_NOT_FOUND(1002)")
    void adjustCredit_userNotFound_shouldThrow() {
        when(userMapper.selectById(999L)).thenReturn(null);
        CreditAdjustDTO dto = new CreditAdjustDTO(999L, 2, "订单评价", null);

        assertThatThrownBy(() -> userService.adjustCredit(dto))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ResultCode.USER_NOT_FOUND.getCode()));
        verify(userMapper, never()).updateCreditScore(anyLong(), any());
    }

    /* ============================ 修改密码 ============================ */

    @Test
    @DisplayName("改密码-原密码错误抛出 OLD_PASSWORD_ERROR(1005)")
    void updatePassword_oldPasswordError_shouldThrow() {
        UserContext.set(buildLoginUser(4L, "buyer01", CommonConstants.ROLE_USER));
        SysUserZlf user = buildUser(4L, "buyer01", "王者收藏家", CommonConstants.ROLE_USER, 1, 100);
        when(userMapper.selectById(4L)).thenReturn(user);
        when(passwordEncoder.matches("oldWrong", user.getPassword())).thenReturn(false);
        PasswordUpdateDTO dto = new PasswordUpdateDTO();
        dto.setOldPassword("oldWrong");
        dto.setNewPassword("newPassword123");

        assertThatThrownBy(() -> userService.updatePassword(dto))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ResultCode.OLD_PASSWORD_ERROR.getCode()));
        verify(userMapper, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    @DisplayName("改密码-原密码正确则写入新的 BCrypt 哈希")
    void updatePassword_success() {
        UserContext.set(buildLoginUser(4L, "buyer01", CommonConstants.ROLE_USER));
        SysUserZlf user = buildUser(4L, "buyer01", "王者收藏家", CommonConstants.ROLE_USER, 1, 100);
        when(userMapper.selectById(4L)).thenReturn(user);
        when(passwordEncoder.matches("oldRight", user.getPassword())).thenReturn(true);
        when(passwordEncoder.encode("newPassword123")).thenReturn("$2a$10$newEncodedHash");
        PasswordUpdateDTO dto = new PasswordUpdateDTO();
        dto.setOldPassword("oldRight");
        dto.setNewPassword("newPassword123");

        userService.updatePassword(dto);

        verify(userMapper).updatePassword(4L, "$2a$10$newEncodedHash");
    }

    /* ============================ 用户状态 ============================ */

    @Test
    @DisplayName("状态-管理员不能禁用自己，抛出 CANNOT_OPERATE_SELF(1007)")
    void updateStatus_cannotDisableSelf_shouldThrow() {
        UserContext.set(buildLoginUser(1L, "admin", CommonConstants.ROLE_ADMIN));
        UserStatusDTO dto = new UserStatusDTO();
        dto.setStatus(CommonConstants.USER_STATUS_DISABLED);

        assertThatThrownBy(() -> userService.updateStatus(1L, dto))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ResultCode.CANNOT_OPERATE_SELF.getCode()));
        verify(userMapper, never()).updateStatus(anyLong(), any());
    }

    @Test
    @DisplayName("状态-管理员禁用其他用户成功")
    void updateStatus_disableOtherUser_success() {
        UserContext.set(buildLoginUser(1L, "admin", CommonConstants.ROLE_ADMIN));
        SysUserZlf target = buildUser(4L, "buyer01", "王者收藏家", CommonConstants.ROLE_USER, 1, 100);
        when(userMapper.selectById(4L)).thenReturn(target);
        UserStatusDTO dto = new UserStatusDTO();
        dto.setStatus(CommonConstants.USER_STATUS_DISABLED);

        userService.updateStatus(4L, dto);

        verify(userMapper).updateStatus(4L, CommonConstants.USER_STATUS_DISABLED);
    }

    @Test
    @DisplayName("状态-公开查询返回 valid 与状态文本")
    void getUserStatus_shouldReturnValidFlag() {
        SysUserZlf disabledUser = buildUser(4L, "buyer01", "王者收藏家", CommonConstants.ROLE_USER, 0, 100);
        when(userMapper.selectById(4L)).thenReturn(disabledUser);

        UserStatusVO vo = userService.getUserStatus(4L);

        assertThat(vo.getUserId()).isEqualTo(4L);
        assertThat(vo.getStatus()).isZero();
        assertThat(vo.getStatusText()).isEqualTo("禁用");
        assertThat(vo.getValid()).isFalse();
    }

    /* ============================ 测试辅助方法 ============================ */

    private UserRegisterDTO buildRegisterDTO(String username, String password, String nickname, String phone) {
        UserRegisterDTO dto = new UserRegisterDTO();
        dto.setUsername(username);
        dto.setPassword(password);
        dto.setNickname(nickname);
        dto.setPhone(phone);
        dto.setEmail(username + "@zlf-game.com");
        return dto;
    }

    private UserLoginDTO buildLoginDTO(String username, String password) {
        UserLoginDTO dto = new UserLoginDTO();
        dto.setUsername(username);
        dto.setPassword(password);
        return dto;
    }

    private SysUserZlf buildUser(Long id, String username, String nickname, String role,
                                 Integer status, Integer creditScore) {
        SysUserZlf user = new SysUserZlf();
        user.setId(id);
        user.setUsername(username);
        user.setPassword("$2a$10$storedHash");
        user.setNickname(nickname);
        user.setPhone("1380000000" + id);
        user.setEmail(username + "@zlf-game.com");
        user.setAvatar("https://cdn.zlf-game.com/avatar/" + username + ".png");
        user.setRole(role);
        user.setStatus(status);
        user.setCreditScore(creditScore);
        user.setRealNameStatus(1);
        user.setBio("测试用户简介");
        user.setCreateTime(LocalDateTime.of(2026, 1, 1, 10, 0, 0));
        return user;
    }

    private LoginUser buildLoginUser(Long id, String username, String role) {
        return new LoginUser(id, username, username + "-昵称", role, "mock-jwt-token");
    }

    private Set<String> fieldNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
                .map(Field::getName)
                .collect(Collectors.toSet());
    }
}
