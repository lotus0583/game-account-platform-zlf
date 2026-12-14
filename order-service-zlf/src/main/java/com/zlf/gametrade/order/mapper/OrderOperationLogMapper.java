package com.zlf.gametrade.order.mapper;

import com.zlf.gametrade.order.entity.OrderOperationLogZlf;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单操作日志 Mapper（order_operation_log_zlf）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Mapper
public interface OrderOperationLogMapper {

    /**
     * 新增操作日志。
     */
    int insert(OrderOperationLogZlf operationLog);

    /**
     * 查询某订单全部操作日志（按时间升序）。
     */
    List<OrderOperationLogZlf> selectByOrderNo(@Param("orderNo") String orderNo);
}
