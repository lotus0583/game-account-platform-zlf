package com.zlf.gametrade.user.service;

import com.zlf.gametrade.common.api.dto.CreditAdjustDTO;
import com.zlf.gametrade.common.api.vo.UserValidateVO;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.user.dto.PasswordUpdateDTO;
import com.zlf.gametrade.user.dto.UserLoginDTO;
import com.zlf.gametrade.user.dto.UserRegisterDTO;
import com.zlf.gametrade.user.dto.UserStatusDTO;
import com.zlf.gametrade.user.dto.UserUpdateDTO;
import com.zlf.gametrade.user.vo.UserLoginVO;
import com.zlf.gametrade.user.vo.UserPublicVO;
import com.zlf.gametrade.user.vo.UserStatisticsVO;
import com.zlf.gametrade.user.vo.UserStatusVO;
import com.zlf.gametrade.user.vo.UserVO;

/**
 * 用户服务业务接口。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>覆盖用户注册登录、个人信息、密码、状态管理、信用分与内部校验接口；
 * 业务校验失败统一抛出 {@code BusinessException}，由全局异常处理器转换为标准响应。</p>
 *
 * @author zlf
 */
public interface UserService {

    /**
     * 用户注册：用户名唯一、密码 BCrypt 加密，默认角色 USER、状态启用、信用分 100。
     *
     * @param dto 注册请求
     * @return 注册成功的用户信息
     */
    UserVO register(UserRegisterDTO dto);

    /**
     * 用户登录：校验用户存在、密码匹配、状态启用，成功后签发 JWT 并记录登录日志。
     *
     * @param dto 登录请求
     * @return 登录结果（令牌 + 用户信息）
     */
    UserLoginVO login(UserLoginDTO dto);

    /**
     * 退出登录：JWT 无状态，仅记录当前用户登出日志。
     */
    void logout();

    /**
     * 查询当前登录用户信息。
     *
     * @return 用户信息
     */
    UserVO getCurrentUser();

    /**
     * 根据编号查询用户公开信息（不含用户名/手机号/邮箱/密码）。
     *
     * @param id 用户编号
     * @return 用户公开信息
     */
    UserPublicVO getPublicUser(Long id);

    /**
     * 修改用户资料：本人或管理员可操作，仅更新传入的非空字段。
     *
     * @param id  目标用户编号
     * @param dto 修改请求
     * @return 修改后的用户信息
     */
    UserVO updateUser(Long id, UserUpdateDTO dto);

    /**
     * 修改当前登录用户密码：校验原密码后重新 BCrypt 加密存储。
     *
     * @param dto 修改密码请求
     */
    void updatePassword(PasswordUpdateDTO dto);

    /**
     * 管理员修改用户状态：不能禁用自己。
     *
     * @param id  目标用户编号
     * @param dto 状态请求
     */
    void updateStatus(Long id, UserStatusDTO dto);

    /**
     * 查询用户状态（公开接口）。
     *
     * @param id 用户编号
     * @return 用户状态信息
     */
    UserStatusVO getUserStatus(Long id);

    /**
     * 管理员分页查询用户列表，支持用户名/昵称/手机号模糊、角色、状态过滤。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @param keyword  模糊关键字
     * @param role     角色过滤
     * @param status   状态过滤
     * @return 用户分页结果
     */
    PageResult<UserVO> pageUsers(Integer pageNum, Integer pageSize, String keyword, String role, Integer status);

    /**
     * 用户统计：总数、启用/禁用数、管理员/普通用户数、今日注册数。
     *
     * @return 统计数据
     */
    UserStatisticsVO getStatistics();

    /**
     * 内部接口：校验用户有效性（存在且状态为启用）。
     *
     * @param id 用户编号
     * @return 校验结果，用户不存在时 valid=false
     */
    UserValidateVO validateUser(Long id);

    /**
     * 内部接口：调整用户信用分（结果限制在 0~200）。
     *
     * @param dto 信用分调整请求
     * @return 调整后的信用分
     */
    Integer adjustCredit(CreditAdjustDTO dto);
}
