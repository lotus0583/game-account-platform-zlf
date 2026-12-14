package com.zlf.gametrade.product.mapper;

import com.zlf.gametrade.common.api.vo.AccountInternalVO;
import com.zlf.gametrade.product.dto.AccountQueryDTO;
import com.zlf.gametrade.product.entity.GameAccountZlf;
import com.zlf.gametrade.product.vo.AccountDetailVO;
import com.zlf.gametrade.product.vo.AccountListVO;
import com.zlf.gametrade.product.vo.AccountStatisticsVO;
import com.zlf.gametrade.product.vo.GameCountVO;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 账号商品 Mapper（game_account_zlf，核心商品表）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface AccountMapper {

    /**
     * 新增账号商品。
     *
     * @param account 账号商品实体
     * @return 影响行数
     */
    int insert(GameAccountZlf account);

    /**
     * 按主键查询账号商品实体（未删除）。
     *
     * @param id 账号商品编号
     * @return 实体，不存在返回 null
     */
    GameAccountZlf selectById(@Param("id") Long id);

    /**
     * 按主键查询账号商品详情（含描述、标签、联系方式、外部链接、审核意见）。
     *
     * @param id 账号商品编号
     * @return 详情 VO，不存在返回 null
     */
    AccountDetailVO selectDetailById(@Param("id") Long id);

    /**
     * 按主键查询内部接口使用的账号信息（订单服务调用）。
     *
     * @param id 账号商品编号
     * @return 内部 VO，不存在返回 null
     */
    AccountInternalVO selectInternalById(@Param("id") Long id);

    /**
     * 分页检索账号商品（PageHelper 分页）。
     *
     * @param query 查询条件
     * @return 列表（不含卖家昵称，由服务层补全）
     */
    List<AccountListVO> selectPage(@Param("q") AccountQueryDTO query);

    /**
     * 查询我的商品（PageHelper 分页）。
     *
     * @param sellerId 卖家编号
     * @param status   商品状态（可空）
     * @return 列表
     */
    List<AccountListVO> selectMine(@Param("sellerId") Long sellerId,
                                   @Param("status") String status);

    /**
     * 查询热门在售商品（按浏览数+收藏数降序）。
     *
     * @param limit 条数
     * @return 列表
     */
    List<AccountListVO> selectHot(@Param("limit") int limit);

    /**
     * 浏览量 +1。
     *
     * @param id 账号商品编号
     * @return 影响行数
     */
    int incrementViewCount(@Param("id") Long id);

    /**
     * 动态修改账号商品（仅更新非空字段），条件更新：仅待审核/已下架状态可改。
     *
     * @param account 待更新字段（必须包含 id；auditStatus 非空时同时写入 auditRemark 并重置审核）
     * @return 影响行数
     */
    int updateById(GameAccountZlf account);

    /**
     * 逻辑删除，条件更新：仅待审核/已下架状态可删。
     *
     * @param id 账号商品编号
     * @return 影响行数
     */
    int logicDelete(@Param("id") Long id);

    /**
     * 审核，条件更新：仅 WAIT_AUDIT 可审核。
     *
     * @param id          账号商品编号
     * @param status      目标商品状态
     * @param auditStatus 目标审核状态
     * @param auditRemark 审核意见
     * @return 影响行数
     */
    int audit(@Param("id") Long id,
              @Param("status") String status,
              @Param("auditStatus") String auditStatus,
              @Param("auditRemark") String auditRemark);

    /**
     * 卖家下架，条件更新：仅 ON_SALE 可下架。
     *
     * @param id 账号商品编号
     * @return 影响行数
     */
    int offline(@Param("id") Long id);

    /**
     * 卖家重新上架，条件更新：仅 OFFLINE 且审核通过可上架。
     *
     * @param id 账号商品编号
     * @return 影响行数
     */
    int online(@Param("id") Long id);

    /**
     * 订单锁定，条件更新：仅 ON_SALE 且未删除可锁定（保证不超卖）。
     *
     * @param id      账号商品编号
     * @param orderNo 订单编号
     * @return 影响行数，0 表示锁定失败
     */
    int lock(@Param("id") Long id, @Param("orderNo") String orderNo);

    /**
     * 订单取消解锁，条件更新：仅释放属于该订单的锁定。
     *
     * @param id      账号商品编号
     * @param orderNo 订单编号
     * @return 影响行数，0 表示不是该订单锁定
     */
    int unlock(@Param("id") Long id, @Param("orderNo") String orderNo);

    /**
     * 确认交易售出，条件更新：仅释放属于该订单的锁定并置为 SOLD。
     *
     * @param id      账号商品编号
     * @param orderNo 订单编号
     * @return 影响行数
     */
    int sold(@Param("id") Long id, @Param("orderNo") String orderNo);

    /**
     * 收藏数量增减（不会小于 0）。
     *
     * @param id    账号商品编号
     * @param delta 增量（+1 / -1）
     * @return 影响行数
     */
    int incrementFavoriteCount(@Param("id") Long id, @Param("delta") int delta);

    /**
     * 查询最新收藏数量。
     *
     * @param id 账号商品编号
     * @return 收藏数量
     */
    Integer selectFavoriteCount(@Param("id") Long id);

    /**
     * 同步账号评分：rating = (rating * rating_count + newRating) / (rating_count + 1)，rating_count + 1。
     *
     * @param id     账号商品编号
     * @param rating 新评分
     * @return 影响行数
     */
    int updateRating(@Param("id") Long id, @Param("rating") BigDecimal rating);

    /**
     * 统计账号商品数据（SQL 聚合）。
     *
     * @return 统计结果（不含 gameCounts）
     */
    AccountStatisticsVO selectStatistics();

    /**
     * 统计各游戏在售账号数量（SQL 聚合）。
     *
     * @return 各游戏在售数量
     */
    List<GameCountVO> selectGameCounts();
}
