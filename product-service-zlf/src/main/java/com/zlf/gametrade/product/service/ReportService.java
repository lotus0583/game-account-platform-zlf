package com.zlf.gametrade.product.service;

import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.product.dto.AccountReportDTO;
import com.zlf.gametrade.product.dto.ReportHandleDTO;
import com.zlf.gametrade.product.vo.ReportVO;

/**
 * 账号举报业务接口（商品服务，扩展功能）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface ReportService {

    /**
     * 举报商品（登录，同一用户对同一商品只能举报一次）。
     *
     * @param accountId 商品编号
     * @param dto       举报请求
     */
    void report(Long accountId, AccountReportDTO dto);

    /**
     * 分页查询举报列表（管理员）。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @param status   处理状态（可空）
     * @return 分页结果
     */
    PageResult<ReportVO> page(Integer pageNum, Integer pageSize, String status);

    /**
     * 处理举报（管理员）。
     *
     * @param id  举报编号
     * @param dto 处理请求
     */
    void handle(Long id, ReportHandleDTO dto);
}
