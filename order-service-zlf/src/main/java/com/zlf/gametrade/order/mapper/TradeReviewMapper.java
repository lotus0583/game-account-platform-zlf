package com.zlf.gametrade.order.mapper;

import com.zlf.gametrade.order.entity.TradeReviewZlf;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 交易评价 Mapper（trade_review_zlf，order_no 唯一键保证一单一评）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Mapper
public interface TradeReviewMapper {

    /**
     * 新增评价。
     */
    int insert(TradeReviewZlf review);

    /**
     * 按订单编号查询评价，null 表示未评价。
     */
    TradeReviewZlf selectByOrderNo(@Param("orderNo") String orderNo);
}
