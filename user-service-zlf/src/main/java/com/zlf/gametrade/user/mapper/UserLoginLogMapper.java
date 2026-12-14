package com.zlf.gametrade.user.mapper;

import com.zlf.gametrade.user.entity.UserLoginLogZlf;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户登录日志 Mapper（MyBatis XML 映射）。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface UserLoginLogMapper {

    /**
     * 新增登录日志。
     *
     * @param loginLog 登录日志实体
     * @return 影响行数
     */
    int insert(UserLoginLogZlf loginLog);

    /**
     * 分页查询指定用户的登录日志（分页由 PageHelper 在业务层开启）。
     *
     * @param userId 用户编号
     * @return 登录日志列表（按登录时间倒序）
     */
    List<UserLoginLogZlf> selectPageByUserId(@Param("userId") Long userId);
}
