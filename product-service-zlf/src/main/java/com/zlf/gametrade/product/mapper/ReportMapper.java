package com.zlf.gametrade.product.mapper;

import com.zlf.gametrade.product.entity.AccountReportZlf;
import com.zlf.gametrade.product.vo.ReportVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 账号举报 Mapper（account_report_zlf，扩展功能）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface ReportMapper {

    /**
     * 新增举报。
     *
     * @param report 举报实体
     * @return 影响行数
     */
    int insert(AccountReportZlf report);

    /**
     * 按主键查询举报。
     *
     * @param id 举报编号
     * @return 举报实体，不存在返回 null
     */
    AccountReportZlf selectById(@Param("id") Long id);

    /**
     * 查询用户对某商品的举报记录（用于去重）。
     *
     * @param reporterId 举报人编号
     * @param accountId  账号商品编号
     * @return 举报实体，未举报返回 null
     */
    AccountReportZlf selectByReporterAndAccount(@Param("reporterId") Long reporterId,
                                                @Param("accountId") Long accountId);

    /**
     * 分页查询举报列表（PageHelper 分页，含商品标题）。
     *
     * @param status 处理状态（可空）
     * @return 举报列表
     */
    List<ReportVO> selectPage(@Param("status") String status);

    /**
     * 处理举报，条件更新：仅 PENDING 可处理。
     *
     * @param id           举报编号
     * @param handleRemark 处理说明
     * @return 影响行数
     */
    int handle(@Param("id") Long id, @Param("handleRemark") String handleRemark);
}
