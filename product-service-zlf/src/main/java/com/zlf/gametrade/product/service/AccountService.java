package com.zlf.gametrade.product.service;

import com.zlf.gametrade.common.api.dto.AccountRatingDTO;
import com.zlf.gametrade.common.api.vo.AccountInternalVO;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.product.dto.AccountAuditDTO;
import com.zlf.gametrade.product.dto.AccountCreateDTO;
import com.zlf.gametrade.product.dto.AccountQueryDTO;
import com.zlf.gametrade.product.dto.AccountUpdateDTO;
import com.zlf.gametrade.product.vo.AccountDetailVO;
import com.zlf.gametrade.product.vo.AccountListVO;
import com.zlf.gametrade.product.vo.AccountStatisticsVO;
import com.zlf.gametrade.product.vo.AccountVO;

import java.util.List;

/**
 * 账号商品业务接口（商品服务核心）。
 *
 * <p>覆盖发布、检索、详情、修改、删除、审核、上下架、我的商品、热门、统计以及内部锁定/解锁/售出/评分接口。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface AccountService {

    /**
     * 发布账号商品（登录）：先 Feign 校验卖家，再校验价格/链接/游戏，初始状态 WAIT_AUDIT。
     *
     * @param dto 发布请求
     * @return 发布结果
     */
    AccountVO publish(AccountCreateDTO dto);

    /**
     * 分页检索账号商品（公开，默认只查在售）。
     *
     * @param query 检索条件
     * @return 分页结果
     */
    PageResult<AccountListVO> page(AccountQueryDTO query);

    /**
     * 查询商品详情（公开，浏览量 +1）。
     *
     * @param id 商品编号
     * @return 商品详情
     */
    AccountDetailVO detail(Long id);

    /**
     * 修改账号商品（本人；仅待审核/已下架可改，修改后重新进入待审核）。
     *
     * @param id  商品编号
     * @param dto 修改请求
     * @return 修改结果
     */
    AccountVO update(Long id, AccountUpdateDTO dto);

    /**
     * 逻辑删除账号商品（本人；仅待审核/已下架可删）。
     *
     * @param id 商品编号
     */
    void delete(Long id);

    /**
     * 审核账号商品（管理员）。
     *
     * @param id  商品编号
     * @param dto 审核请求
     */
    void audit(Long id, AccountAuditDTO dto);

    /**
     * 卖家下架（本人；仅 ON_SALE 可下架）。
     *
     * @param id 商品编号
     */
    void offline(Long id);

    /**
     * 卖家重新上架（本人；仅 OFFLINE 且审核通过可上架）。
     *
     * @param id 商品编号
     */
    void online(Long id);

    /**
     * 查询我的商品（登录，分页）。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @param status   商品状态（可空）
     * @return 分页结果
     */
    PageResult<AccountListVO> myAccounts(Integer pageNum, Integer pageSize, String status);

    /**
     * 查询热门在售商品（公开）。
     *
     * @param limit 条数，默认 5
     * @return 热门商品列表
     */
    List<AccountListVO> hot(Integer limit);

    /**
     * 账号商品统计（管理员）。
     *
     * @return 统计结果
     */
    AccountStatisticsVO statistics();

    /**
     * 内部接口：查询账号商品信息（订单服务调用）。
     *
     * @param id 商品编号
     * @return 内部 VO
     */
    AccountInternalVO internalGet(Long id);

    /**
     * 内部接口：锁定商品（条件更新，仅 ON_SALE 可锁定）。
     *
     * @param id      商品编号
     * @param orderNo 订单编号
     * @return true 锁定成功 / false 锁定失败
     */
    boolean lock(Long id, String orderNo);

    /**
     * 内部接口：解锁商品（仅释放属于该订单的锁定）。
     *
     * @param id      商品编号
     * @param orderNo 订单编号
     * @return true 解锁成功 / false 不是该订单锁定
     */
    boolean unlock(Long id, String orderNo);

    /**
     * 内部接口：确认售出（仅该订单锁定可售出）。
     *
     * @param id      商品编号
     * @param orderNo 订单编号
     * @return true 售出成功 / false 状态不匹配
     */
    boolean sold(Long id, String orderNo);

    /**
     * 内部接口：同步账号评分。
     *
     * @param id  商品编号
     * @param dto 评分请求
     */
    void rating(Long id, AccountRatingDTO dto);
}
