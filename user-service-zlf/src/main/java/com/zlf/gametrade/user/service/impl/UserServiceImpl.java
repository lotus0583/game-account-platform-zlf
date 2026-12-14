package com.zlf.gametrade.user.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zlf.gametrade.common.api.dto.CreditAdjustDTO;
import com.zlf.gametrade.common.api.vo.UserValidateVO;
import com.zlf.gametrade.common.auth.JwtUtils;
import com.zlf.gametrade.common.constant.CommonConstants;
import com.zlf.gametrade.common.context.LoginUser;
import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.common.result.ResultCode;
import com.zlf.gametrade.user.converter.UserConverter;
import com.zlf.gametrade.user.dto.PasswordUpdateDTO;
import com.zlf.gametrade.user.dto.UserLoginDTO;
import com.zlf.gametrade.user.dto.UserRegisterDTO;
import com.zlf.gametrade.user.dto.UserStatusDTO;
import com.zlf.gametrade.user.dto.UserUpdateDTO;
import com.zlf.gametrade.user.entity.SysUserZlf;
import com.zlf.gametrade.user.mapper.UserMapper;
import com.zlf.gametrade.user.service.UserLoginLogService;
import com.zlf.gametrade.user.service.UserService;
import com.zlf.gametrade.user.vo.UserLoginVO;
import com.zlf.gametrade.user.vo.UserPublicVO;
import com.zlf.gametrade.user.vo.UserStatisticsVO;
import com.zlf.gametrade.user.vo.UserStatusVO;
import com.zlf.gametrade.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 用户服务业务实现。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>实现要点：密码 BCrypt 加密；登录失败统一返回 1003；禁用用户禁止登录（1004）；
 * 登录成功/失败均写登录日志；对外查询统一转换为 VO，避免泄漏密码。</p>
 *
 * @author zlf
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    /** 信用分上限 */
    private static final int CREDIT_SCORE_MAX = 200;

    /** 信用分下限 */
    private static final int CREDIT_SCORE_MIN = 0;

    /** 新用户默认信用分 */
    private static final int CREDIT_SCORE_DEFAULT = 100;

    /** 默认页码 */
    private static final int DEFAULT_PAGE_NUM = 1;

    /** 默认每页条数 */
    private static final int DEFAULT_PAGE_SIZE = 10;

    /** 每页最大条数 */
    private static final int MAX_PAGE_SIZE = 100;

    private final UserMapper userMapper;
    private final UserLoginLogService userLoginLogService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    @Override
    public UserVO register(UserRegisterDTO dto) {
        String username = dto.getUsername().trim();
        // 1. 用户名查重（数据库唯一索引兜底）
        SysUserZlf exists = userMapper.selectByUsername(username);
        if (exists != null) {
            throw new BusinessException(ResultCode.USERNAME_EXISTS);
        }
        // 2. 手机号可选，但填写时必须唯一（数据库唯一索引兜底）
        String phone = normalize(dto.getPhone());
        if (phone != null) {
            if (userMapper.countByPhone(phone, null) > 0) {
                throw new BusinessException(ResultCode.CONFLICT, "该手机号已被其他用户注册，请更换手机号（zlf）");
            }
        }
        // 3. 组装实体：密码 BCrypt 加密，默认角色 USER、状态启用、信用分 100
        SysUserZlf user = new SysUserZlf();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname().trim());
        user.setPhone(phone);
        user.setEmail(normalize(dto.getEmail()));
        user.setRole(CommonConstants.ROLE_USER);
        user.setStatus(CommonConstants.USER_STATUS_ENABLED);
        user.setCreditScore(CREDIT_SCORE_DEFAULT);
        user.setRealNameStatus(0);
        userMapper.insert(user);
        log.info("[ZLF-用户注册] 注册成功 userId={} username={} role={}", user.getId(), username, user.getRole());
        return UserConverter.toVO(user);
    }

    @Override
    public UserLoginVO login(UserLoginDTO dto) {
        String username = dto.getUsername().trim();
        SysUserZlf user = userMapper.selectByUsername(username);
        // 1. 用户不存在：记录失败日志并统一返回 1003（不暴露用户是否存在）
        if (user == null) {
            userLoginLogService.recordLoginLog(null, username, false, "用户不存在");
            log.warn("[ZLF-用户登录] 登录失败，用户不存在 username={}", username);
            throw new BusinessException(ResultCode.LOGIN_FAILED);
        }
        // 2. 密码不匹配
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            userLoginLogService.recordLoginLog(user.getId(), username, false, "密码错误");
            log.warn("[ZLF-用户登录] 登录失败，密码错误 userId={} username={}", user.getId(), username);
            throw new BusinessException(ResultCode.LOGIN_FAILED);
        }
        // 3. 用户被禁用
        if (!UserConverter.isEnabled(user.getStatus())) {
            userLoginLogService.recordLoginLog(user.getId(), username, false, "用户已被禁用");
            log.warn("[ZLF-用户登录] 登录失败，用户已被禁用 userId={} username={}", user.getId(), username);
            throw new BusinessException(ResultCode.USER_DISABLED);
        }
        // 4. 签发 JWT 令牌并记录成功日志
        String token = jwtUtils.createToken(user.getId(), user.getUsername(), user.getNickname(), user.getRole());
        userLoginLogService.recordLoginLog(user.getId(), username, true, null);
        UserLoginVO vo = new UserLoginVO();
        vo.setToken(token);
        vo.setTokenType("Bearer");
        vo.setExpireMinutes(jwtUtils.getExpireMinutes());
        vo.setUser(UserConverter.toVO(user));
        log.info("[ZLF-用户登录] 登录成功 userId={} username={} role={}", user.getId(), username, user.getRole());
        return vo;
    }

    @Override
    public void logout() {
        LoginUser loginUser = UserContext.requireLogin();
        log.info("[ZLF-用户登出] userId={} username={} role={}",
                loginUser.getUserId(), loginUser.getUsername(), loginUser.getRole());
    }

    @Override
    public UserVO getCurrentUser() {
        Long userId = UserContext.requireUserId();
        SysUserZlf user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        return UserConverter.toVO(user);
    }

    @Override
    public UserPublicVO getPublicUser(Long id) {
        SysUserZlf user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        return UserConverter.toPublicVO(user);
    }

    @Override
    public UserVO updateUser(Long id, UserUpdateDTO dto) {
        Long currentUserId = UserContext.requireUserId();
        // 本人或管理员才能修改
        if (!UserContext.isAdmin() && !currentUserId.equals(id)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能修改本人信息（zlf）");
        }
        SysUserZlf user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        SysUserZlf update = new SysUserZlf();
        update.setId(id);
        if (dto.getNickname() != null) {
            String nickname = dto.getNickname().trim();
            update.setNickname(nickname);
            user.setNickname(nickname);
        }
        if (dto.getPhone() != null) {
            String phone = normalize(dto.getPhone());
            if (phone != null && userMapper.countByPhone(phone, id) > 0) {
                throw new BusinessException(ResultCode.CONFLICT, "该手机号已被其他用户使用，请更换手机号（zlf）");
            }
            update.setPhone(phone);
            user.setPhone(phone);
        }
        if (dto.getEmail() != null) {
            String email = normalize(dto.getEmail());
            update.setEmail(email);
            user.setEmail(email);
        }
        if (dto.getAvatar() != null) {
            String avatar = normalize(dto.getAvatar());
            update.setAvatar(avatar);
            user.setAvatar(avatar);
        }
        if (dto.getBio() != null) {
            String bio = normalize(dto.getBio());
            update.setBio(bio);
            user.setBio(bio);
        }
        userMapper.updateById(update);
        log.info("[ZLF-修改用户信息] 操作人={} 目标用户={}", currentUserId, id);
        return UserConverter.toVO(user);
    }

    @Override
    public void updatePassword(PasswordUpdateDTO dto) {
        Long currentUserId = UserContext.requireUserId();
        SysUserZlf user = userMapper.selectById(currentUserId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.OLD_PASSWORD_ERROR);
        }
        userMapper.updatePassword(currentUserId, passwordEncoder.encode(dto.getNewPassword()));
        log.info("[ZLF-修改密码] userId={} username={} 密码修改成功", currentUserId, user.getUsername());
    }

    @Override
    public void updateStatus(Long id, UserStatusDTO dto) {
        Long currentUserId = UserContext.requireUserId();
        Integer status = dto.getStatus();
        if (status == null || (status != CommonConstants.USER_STATUS_ENABLED
                && status != CommonConstants.USER_STATUS_DISABLED)) {
            throw new BusinessException(ResultCode.USER_STATUS_ILLEGAL);
        }
        // 管理员不能禁用自己，避免把自己锁在系统外
        if (status == CommonConstants.USER_STATUS_DISABLED && currentUserId.equals(id)) {
            throw new BusinessException(ResultCode.CANNOT_OPERATE_SELF, "不能禁用当前登录的管理员账号（zlf）");
        }
        SysUserZlf user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        userMapper.updateStatus(id, status);
        log.info("[ZLF-修改用户状态] 管理员={} 将用户 {}/{} 状态由 {} 修改为 {}", currentUserId,
                id, user.getUsername(), UserConverter.statusText(user.getStatus()),
                UserConverter.statusText(status));
    }

    @Override
    public UserStatusVO getUserStatus(Long id) {
        SysUserZlf user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        return UserConverter.toStatusVO(user);
    }

    @Override
    public PageResult<UserVO> pageUsers(Integer pageNum, Integer pageSize, String keyword, String role, Integer status) {
        int num = (pageNum == null || pageNum < 1) ? DEFAULT_PAGE_NUM : pageNum;
        int size = (pageSize == null || pageSize < 1) ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        String keywordFilter = StringUtils.hasText(keyword) ? keyword.trim() : null;
        String roleFilter = StringUtils.hasText(role) ? role.trim().toUpperCase() : null;
        PageHelper.startPage(num, size);
        List<SysUserZlf> list = userMapper.selectPageList(keywordFilter, roleFilter, status);
        PageInfo<SysUserZlf> pageInfo = new PageInfo<>(list);
        return PageResult.of(pageInfo.getList(), pageInfo.getTotal(), num, size, UserConverter::toVO);
    }

    @Override
    public UserStatisticsVO getStatistics() {
        UserStatisticsVO statistics = userMapper.selectStatistics();
        return statistics == null ? UserStatisticsVO.empty() : statistics;
    }

    @Override
    public UserValidateVO validateUser(Long id) {
        SysUserZlf user = userMapper.selectById(id);
        UserValidateVO vo = new UserValidateVO();
        vo.setUserId(id);
        if (user == null) {
            // 用户不存在时返回 valid=false，由调用方决定业务处理，避免内部接口直接报错
            vo.setValid(Boolean.FALSE);
            log.warn("[ZLF-内部接口] 校验用户有效性：用户不存在 userId={}", id);
            return vo;
        }
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setCreditScore(user.getCreditScore());
        vo.setValid(UserConverter.isEnabled(user.getStatus()));
        return vo;
    }

    @Override
    public Integer adjustCredit(CreditAdjustDTO dto) {
        SysUserZlf user = userMapper.selectById(dto.getUserId());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        int current = user.getCreditScore() == null ? CREDIT_SCORE_DEFAULT : user.getCreditScore();
        int delta = dto.getDelta() == null ? 0 : dto.getDelta();
        int target = Math.max(CREDIT_SCORE_MIN, Math.min(CREDIT_SCORE_MAX, current + delta));
        if (target != current) {
            userMapper.updateCreditScore(user.getId(), target);
        }
        log.info("[ZLF-信用分调整] userId={} 变化={} 原信用分={} 调整后={} 原因={} 订单={}",
                user.getId(), delta, current, target, dto.getReason(), dto.getOrderNo());
        return target;
    }

    /**
     * 去掉首尾空格；全部为空白时返回 null。
     *
     * @param value 原始字符串
     * @return 规范化后的字符串或 null
     */
    private String normalize(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
