package com.zlf.gametrade.user.mapper;

import com.zlf.gametrade.user.entity.SysUserZlf;
import com.zlf.gametrade.user.vo.UserStatisticsVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户信息 Mapper（MyBatis XML 映射）。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>SQL 全部位于 {@code resources/mapper/UserMapper.xml}，统一使用 {@code #{}} 占位符防止 SQL 注入。</p>
 *
 * @author zlf
 */
public interface UserMapper {

    /**
     * 根据主键查询未删除的用户。
     *
     * @param id 用户编号
     * @return 用户实体，不存在返回 null
     */
    SysUserZlf selectById(@Param("id") Long id);

    /**
     * 根据用户名查询未删除的用户（注册查重、登录使用）。
     *
     * @param username 用户名
     * @return 用户实体，不存在返回 null
     */
    SysUserZlf selectByUsername(@Param("username") String username);

    /**
     * 统计手机号已被占用的用户数（注册/修改资料时校验手机号唯一）。
     *
     * @param phone     手机号
     * @param excludeId 需要排除的用户编号（修改资料时排除自身，可为 null）
     * @return 占用数量
     */
    int countByPhone(@Param("phone") String phone, @Param("excludeId") Long excludeId);

    /**
     * 新增用户（主键自增回填）。
     *
     * @param user 用户实体
     * @return 影响行数
     */
    int insert(SysUserZlf user);

    /**
     * 按需更新用户资料（仅更新非空字段）。
     *
     * @param user 用户实体（必须包含 id）
     * @return 影响行数
     */
    int updateById(SysUserZlf user);

    /**
     * 更新密码哈希值。
     *
     * @param id       用户编号
     * @param password 新密码哈希（BCrypt）
     * @return 影响行数
     */
    int updatePassword(@Param("id") Long id, @Param("password") String password);

    /**
     * 更新用户状态。
     *
     * @param id     用户编号
     * @param status 状态：1 启用 / 0 禁用
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 更新信用分。
     *
     * @param id          用户编号
     * @param creditScore 信用分（0~200）
     * @return 影响行数
     */
    int updateCreditScore(@Param("id") Long id, @Param("creditScore") Integer creditScore);

    /**
     * 管理员分页查询用户列表（分页由 PageHelper 在业务层开启）。
     *
     * @param keyword 用户名/昵称/手机号模糊关键字（可空）
     * @param role    角色过滤（可空）
     * @param status  状态过滤（可空）
     * @return 用户列表
     */
    List<SysUserZlf> selectPageList(@Param("keyword") String keyword,
                                    @Param("role") String role,
                                    @Param("status") Integer status);

    /**
     * 统计用户总数、启用/禁用数、管理员/普通用户数、今日注册数。
     *
     * @return 统计结果
     */
    UserStatisticsVO selectStatistics();
}
