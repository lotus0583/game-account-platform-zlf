package com.zlf.gametrade.product.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.common.result.ResultCode;
import com.zlf.gametrade.product.dto.AccountReportDTO;
import com.zlf.gametrade.product.dto.ReportHandleDTO;
import com.zlf.gametrade.product.entity.AccountReportZlf;
import com.zlf.gametrade.product.entity.GameAccountZlf;
import com.zlf.gametrade.product.mapper.AccountMapper;
import com.zlf.gametrade.product.mapper.ReportMapper;
import com.zlf.gametrade.product.service.ReportService;
import com.zlf.gametrade.product.service.support.AccountListEnricher;
import com.zlf.gametrade.product.vo.ReportVO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 账号举报业务实现（商品服务，扩展功能）。
 *
 * <p>同一用户对同一商品只能举报一次（唯一索引 + 预校验）；管理员可分页查询并处理举报。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportServiceImpl.class);

    private static final String REPORT_STATUS_PENDING = "PENDING";

    private static final String REPORT_STATUS_HANDLED = "HANDLED";

    private static final int DEFAULT_PAGE_SIZE = 10;

    private static final int MAX_PAGE_SIZE = 100;

    private final ReportMapper reportMapper;
    private final AccountMapper accountMapper;
    private final AccountListEnricher accountListEnricher;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void report(Long accountId, AccountReportDTO dto) {
        Long reporterId = UserContext.requireUserId();
        GameAccountZlf account = accountMapper.selectById(accountId);
        if (account == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        if (reportMapper.selectByReporterAndAccount(reporterId, accountId) != null) {
            throw new BusinessException(ResultCode.REPORT_EXISTS);
        }
        try {
            AccountReportZlf report = new AccountReportZlf();
            report.setAccountId(accountId);
            report.setReporterId(reporterId);
            report.setReportType(dto.getReportType() == null ? null : dto.getReportType().trim());
            report.setContent(dto.getContent());
            report.setStatus(REPORT_STATUS_PENDING);
            report.setCreateTime(LocalDateTime.now());
            reportMapper.insert(report);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ResultCode.REPORT_EXISTS);
        }
        log.info("[ZLF-商品服务] 用户举报商品 userId={} accountId={} type={}",
                reporterId, accountId, dto.getReportType());
    }

    @Override
    public PageResult<ReportVO> page(Integer pageNum, Integer pageSize, String status) {
        UserContext.requireAdmin();
        String conditionStatus = null;
        if (StringUtils.hasText(status)) {
            conditionStatus = status.trim();
            if (!REPORT_STATUS_PENDING.equals(conditionStatus) && !REPORT_STATUS_HANDLED.equals(conditionStatus)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "status 参数不合法（PENDING/HANDLED）");
            }
        }
        int num = (pageNum == null || pageNum < 1) ? 1 : pageNum;
        int size = (pageSize == null || pageSize < 1) ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        PageHelper.startPage(num, size);
        List<ReportVO> list = reportMapper.selectPage(conditionStatus);
        PageInfo<ReportVO> pageInfo = new PageInfo<>(list);
        fillReporterNames(list);
        return PageResult.of(list, pageInfo.getTotal(), num, size, Function.identity());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long id, ReportHandleDTO dto) {
        UserContext.requireAdmin();
        AccountReportZlf report = reportMapper.selectById(id);
        if (report == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "举报记录不存在");
        }
        if (!REPORT_STATUS_PENDING.equals(report.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "该举报已处理，不能重复处理");
        }
        int rows = reportMapper.handle(id, dto.getHandleRemark() == null ? null : dto.getHandleRemark().trim());
        if (rows == 0) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "该举报已处理，不能重复处理");
        }
        log.info("[ZLF-商品服务] 管理员处理举报 reportId={}", id);
    }

    /**
     * 补全举报人昵称（用户服务不可用时降级为“用户{id}”）。
     */
    private void fillReporterNames(List<ReportVO> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<Long, String> cache = new HashMap<>();
        for (ReportVO vo : list) {
            Long reporterId = vo.getReporterId();
            if (reporterId == null) {
                continue;
            }
            String nickname = cache.get(reporterId);
            if (nickname == null) {
                nickname = accountListEnricher.resolveNickname(reporterId);
                cache.put(reporterId, nickname == null ? "" : nickname);
            }
            vo.setReporterName(StringUtils.hasText(nickname) ? nickname : "用户" + reporterId);
        }
    }
}
