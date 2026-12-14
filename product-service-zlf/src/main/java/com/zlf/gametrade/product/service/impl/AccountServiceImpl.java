package com.zlf.gametrade.product.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zlf.gametrade.common.api.dto.AccountRatingDTO;
import com.zlf.gametrade.common.api.vo.AccountInternalVO;
import com.zlf.gametrade.common.api.vo.UserValidateVO;
import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.common.result.ResultCode;
import com.zlf.gametrade.common.util.IdUtils;
import com.zlf.gametrade.product.converter.AccountConverter;
import com.zlf.gametrade.product.dto.AccountAuditDTO;
import com.zlf.gametrade.product.dto.AccountCreateDTO;
import com.zlf.gametrade.product.dto.AccountQueryDTO;
import com.zlf.gametrade.product.dto.AccountUpdateDTO;
import com.zlf.gametrade.product.entity.GameAccountZlf;
import com.zlf.gametrade.product.entity.GameInfoZlf;
import com.zlf.gametrade.product.feign.UserFeignClient;
import com.zlf.gametrade.product.mapper.AccountImageMapper;
import com.zlf.gametrade.product.mapper.AccountMapper;
import com.zlf.gametrade.product.mapper.FavoriteMapper;
import com.zlf.gametrade.product.mapper.GameMapper;
import com.zlf.gametrade.product.service.AccountService;
import com.zlf.gametrade.product.service.support.AccountListEnricher;
import com.zlf.gametrade.product.util.ImageUtils;
import com.zlf.gametrade.product.util.StatusTextUtils;
import com.zlf.gametrade.product.vo.AccountDetailVO;
import com.zlf.gametrade.product.vo.AccountListVO;
import com.zlf.gametrade.product.vo.AccountStatisticsVO;
import com.zlf.gametrade.product.vo.AccountVO;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static com.zlf.gametrade.common.constant.CommonConstants.*;

/**
 * 账号商品业务实现（商品服务，核心）。
 *
 * <p>关键规则：发布校验卖家（Feign）/价格/外部链接/游戏；检索默认只查在售；修改与删除仅本人且仅限
 * 待审核/已下架；审核、上下架、锁定/解锁/售出均为条件更新，保证状态机安全。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountServiceImpl.class);

    /** 合法商品状态 */
    private static final Set<String> ALLOWED_STATUS = Set.of(
            ACCOUNT_STATUS_WAIT_AUDIT, ACCOUNT_STATUS_ON_SALE, ACCOUNT_STATUS_LOCKED,
            ACCOUNT_STATUS_SOLD, ACCOUNT_STATUS_OFFLINE);

    /** 合法交易类型 */
    private static final Set<String> ALLOWED_TRADE_TYPES = Set.of(
            TRADE_TYPE_SALE, TRADE_TYPE_RENT, TRADE_TYPE_BOTH);

    /** 合法排序方式 */
    private static final Set<String> ALLOWED_SORT_TYPES = Set.of("latest", "priceAsc", "priceDesc", "hot");

    /** 默认每页条数 */
    private static final int DEFAULT_PAGE_SIZE = 10;

    /** 最大每页条数 */
    private static final int MAX_PAGE_SIZE = 100;

    /** 默认热门条数 */
    private static final int DEFAULT_HOT_LIMIT = 5;

    /** 热门最大条数 */
    private static final int MAX_HOT_LIMIT = 50;

    /** 默认账号评分 */
    private static final BigDecimal DEFAULT_RATING = new BigDecimal("5.00");

    /** 评分上限 */
    private static final BigDecimal MAX_RATING = new BigDecimal("5");

    private final AccountMapper accountMapper;
    private final GameMapper gameMapper;
    private final AccountImageMapper accountImageMapper;
    private final FavoriteMapper favoriteMapper;
    private final UserFeignClient userFeignClient;
    private final AccountListEnricher accountListEnricher;

    /* ============================== 发布 ============================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AccountVO publish(AccountCreateDTO dto) {
        Long sellerId = UserContext.requireUserId();
        if (!StringUtils.hasText(dto.getTitle())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "账号标题不能为空");
        }
        // 1. 校验卖家（跨服务调用用户服务）
        validateSeller(sellerId);
        // 2. 校验价格与交易类型匹配
        String tradeType = StringUtils.hasText(dto.getTradeType()) ? dto.getTradeType().trim() : null;
        validateTradeAndPrice(tradeType, dto.getSalePrice(), dto.getRentPrice(), dto.getDeposit());
        // 3. 校验外部链接
        String externalLink = validateExternalLink(dto.getExternalLink());
        // 4. 校验游戏存在且上架，得到分类编号
        GameInfoZlf game = requireOnSaleGame(dto.getGameId());

        LocalDateTime now = LocalDateTime.now();
        GameAccountZlf account = new GameAccountZlf();
        account.setListingNo(IdUtils.listingNo());
        account.setSellerId(sellerId);
        account.setGameId(game.getId());
        account.setCategoryId(game.getCategoryId());
        account.setServerName(dto.getServerName());
        account.setPlatform(dto.getPlatform());
        account.setTitle(dto.getTitle().trim());
        account.setDescription(dto.getDescription());
        account.setAccountLevel(dto.getAccountLevel());
        account.setRankTitle(dto.getRankTitle());
        account.setHeroCount(dto.getHeroCount());
        account.setSkinCount(dto.getSkinCount());
        account.setSalePrice(nullToZero(dto.getSalePrice()));
        account.setRentPrice(nullToZero(dto.getRentPrice()));
        account.setDeposit(nullToZero(dto.getDeposit()));
        account.setTradeType(tradeType);
        account.setExternalLink(externalLink);
        account.setContactType(dto.getContactType());
        account.setContactValue(dto.getContactValue());
        account.setImages(ImageUtils.toJson(dto.getImages()));
        account.setTags(dto.getTags());
        account.setAuditStatus(AUDIT_WAIT);
        account.setStatus(ACCOUNT_STATUS_WAIT_AUDIT);
        account.setRating(DEFAULT_RATING);
        account.setRatingCount(0);
        account.setViewCount(0);
        account.setFavoriteCount(0);
        account.setCreateTime(now);
        account.setUpdateTime(now);
        account.setDeleted(0);

        accountMapper.insert(account);
        saveImages(account.getId(), dto.getImages());
        log.info("[ZLF-商品服务] 发布账号商品成功 accountId={} listingNo={} sellerId={} tradeType={}",
                account.getId(), account.getListingNo(), sellerId, tradeType);
        return AccountConverter.toAccountVO(account);
    }

    /* ============================== 检索 / 详情 ============================== */

    @Override
    public PageResult<AccountListVO> page(AccountQueryDTO query) {
        AccountQueryDTO condition = query == null ? new AccountQueryDTO() : query;
        int pageNum = normalizePageNum(condition.getPageNum());
        int pageSize = normalizePageSize(condition.getPageSize());
        condition.setPageNum(pageNum);
        condition.setPageSize(pageSize);
        applyPublicQueryRules(condition);

        PageHelper.startPage(pageNum, pageSize);
        List<AccountListVO> list = accountMapper.selectPage(condition);
        PageInfo<AccountListVO> pageInfo = new PageInfo<>(list);
        accountListEnricher.enrich(list);
        return PageResult.of(list, pageInfo.getTotal(), pageNum, pageSize, Function.identity());
    }

    @Override
    public AccountDetailVO detail(Long id) {
        AccountDetailVO detail = accountMapper.selectDetailById(id);
        if (detail == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        // 状态中文文本（列表/详情统一由 StatusTextUtils 生成）
        detail.setStatusText(StatusTextUtils.accountStatusText(detail.getStatus()));
        // 浏览量 +1（并发安全的条件自增）
        accountMapper.incrementViewCount(id);
        detail.setViewCount(detail.getViewCount() == null ? 1 : detail.getViewCount() + 1);
        // 图片：优先图片明细表，其次解析 images JSON 文本
        List<String> images = accountImageMapper.selectUrlsByAccountId(id);
        if (images == null || images.isEmpty()) {
            images = ImageUtils.parse(detail.getImagesJson());
        }
        detail.setImages(images);
        if (!images.isEmpty()) {
            detail.setCoverImage(images.get(0));
        }
        // 卖家昵称：详情 SQL 不含用户库字段，通过用户服务补全（失败降级为“用户{id}”）
        String sellerNickname = accountListEnricher.resolveNickname(detail.getSellerId());
        detail.setSellerName(StringUtils.hasText(sellerNickname)
                ? sellerNickname : "用户" + detail.getSellerId());
        // 收藏状态：未登录为 null
        Long currentUserId = UserContext.getUserIdOrNull();
        if (currentUserId != null) {
            detail.setFavorited(favoriteMapper.selectByUserAndAccount(currentUserId, id) != null);
        }
        return detail;
    }

    /* ============================== 修改 / 删除 ============================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AccountVO update(Long id, AccountUpdateDTO dto) {
        Long currentUserId = UserContext.requireUserId();
        GameAccountZlf account = getExistingAccount(id);
        checkOwner(account, currentUserId);
        if (!ACCOUNT_STATUS_WAIT_AUDIT.equals(account.getStatus())
                && !ACCOUNT_STATUS_OFFLINE.equals(account.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "仅待审核或已下架的商品可以修改");
        }

        GameAccountZlf update = new GameAccountZlf();
        update.setId(id);
        if (dto.getGameId() != null && !dto.getGameId().equals(account.getGameId())) {
            GameInfoZlf game = requireOnSaleGame(dto.getGameId());
            update.setGameId(game.getId());
            update.setCategoryId(game.getCategoryId());
        }
        // 价格与交易类型：未传则沿用原值，再统一校验
        String tradeType = StringUtils.hasText(dto.getTradeType()) ? dto.getTradeType().trim() : account.getTradeType();
        BigDecimal salePrice = dto.getSalePrice() != null ? dto.getSalePrice() : account.getSalePrice();
        BigDecimal rentPrice = dto.getRentPrice() != null ? dto.getRentPrice() : account.getRentPrice();
        BigDecimal deposit = dto.getDeposit() != null ? dto.getDeposit() : account.getDeposit();
        validateTradeAndPrice(tradeType, salePrice, rentPrice, deposit);
        update.setTradeType(tradeType);
        update.setSalePrice(nullToZero(salePrice));
        update.setRentPrice(nullToZero(rentPrice));
        update.setDeposit(nullToZero(deposit));
        update.setExternalLink(validateExternalLink(dto.getExternalLink()));

        update.setServerName(dto.getServerName());
        update.setPlatform(dto.getPlatform());
        update.setTitle(StringUtils.hasText(dto.getTitle()) ? dto.getTitle().trim() : null);
        update.setDescription(dto.getDescription());
        update.setAccountLevel(dto.getAccountLevel());
        update.setRankTitle(dto.getRankTitle());
        update.setHeroCount(dto.getHeroCount());
        update.setSkinCount(dto.getSkinCount());
        update.setContactType(dto.getContactType());
        update.setContactValue(dto.getContactValue());
        update.setTags(dto.getTags());
        if (dto.getImages() != null) {
            update.setImages(ImageUtils.toJson(dto.getImages()));
        }
        // 修改后重新进入待审核
        update.setStatus(ACCOUNT_STATUS_WAIT_AUDIT);
        update.setAuditStatus(AUDIT_WAIT);
        update.setAuditRemark(null);

        int rows = accountMapper.updateById(update);
        if (rows == 0) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "商品状态已变化，请刷新后重试");
        }
        if (dto.getImages() != null) {
            accountImageMapper.deleteByAccountId(id);
            saveImages(id, dto.getImages());
        }
        log.info("[ZLF-商品服务] 修改账号商品成功 accountId={} sellerId={}（重新进入待审核）", id, currentUserId);

        AccountVO vo = new AccountVO();
        vo.setId(id);
        vo.setListingNo(account.getListingNo());
        vo.setTitle(update.getTitle() != null ? update.getTitle() : account.getTitle());
        vo.setStatus(ACCOUNT_STATUS_WAIT_AUDIT);
        vo.setAuditStatus(AUDIT_WAIT);
        vo.setCreateTime(account.getCreateTime());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Long currentUserId = UserContext.requireUserId();
        GameAccountZlf account = getExistingAccount(id);
        checkOwner(account, currentUserId);
        if (!ACCOUNT_STATUS_WAIT_AUDIT.equals(account.getStatus())
                && !ACCOUNT_STATUS_OFFLINE.equals(account.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "在售、锁定或已售出的商品不能删除");
        }
        int rows = accountMapper.logicDelete(id);
        if (rows == 0) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "商品状态已变化，请刷新后重试");
        }
        log.info("[ZLF-商品服务] 逻辑删除账号商品 accountId={} sellerId={}", id, currentUserId);
    }

    /* ============================== 审核 / 上下架 ============================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, AccountAuditDTO dto) {
        UserContext.requireAdmin();
        GameAccountZlf account = getExistingAccount(id);
        if (!ACCOUNT_STATUS_WAIT_AUDIT.equals(account.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "仅待审核状态的商品可以审核");
        }
        boolean pass = Boolean.TRUE.equals(dto.getPass());
        String targetStatus = pass ? ACCOUNT_STATUS_ON_SALE : ACCOUNT_STATUS_WAIT_AUDIT;
        String auditStatus = pass ? AUDIT_PASS : AUDIT_REJECT;
        String remark = dto.getAuditRemark();
        if (!StringUtils.hasText(remark)) {
            remark = pass ? "审核通过" : "审核驳回，请修改后重新提交";
        }
        int rows = accountMapper.audit(id, targetStatus, auditStatus, remark.trim());
        if (rows == 0) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "商品状态已变化，请刷新后重试");
        }
        log.info("[ZLF-商品服务] 审核账号商品 accountId={} pass={} targetStatus={}", id, pass, targetStatus);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offline(Long id) {
        Long currentUserId = UserContext.requireUserId();
        GameAccountZlf account = getExistingAccount(id);
        checkOwner(account, currentUserId);
        if (!ACCOUNT_STATUS_ON_SALE.equals(account.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "仅在售状态的商品可以下架");
        }
        int rows = accountMapper.offline(id);
        if (rows == 0) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "商品状态已变化，请刷新后重试");
        }
        log.info("[ZLF-商品服务] 卖家下架商品 accountId={} sellerId={}", id, currentUserId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void online(Long id) {
        Long currentUserId = UserContext.requireUserId();
        GameAccountZlf account = getExistingAccount(id);
        checkOwner(account, currentUserId);
        if (!ACCOUNT_STATUS_OFFLINE.equals(account.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "仅已下架状态的商品可以重新上架");
        }
        if (!AUDIT_PASS.equals(account.getAuditStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "商品未通过审核，不能上架");
        }
        int rows = accountMapper.online(id);
        if (rows == 0) {
            throw new BusinessException(ResultCode.ACCOUNT_STATUS_ILLEGAL, "商品状态已变化，请刷新后重试");
        }
        log.info("[ZLF-商品服务] 卖家重新上架商品 accountId={} sellerId={}", id, currentUserId);
    }

    /* ============================== 我的商品 / 热门 / 统计 ============================== */

    @Override
    public PageResult<AccountListVO> myAccounts(Integer pageNum, Integer pageSize, String status) {
        Long sellerId = UserContext.requireUserId();
        String conditionStatus = null;
        if (StringUtils.hasText(status)) {
            conditionStatus = status.trim();
            if (!ALLOWED_STATUS.contains(conditionStatus)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "status 参数不合法");
            }
        }
        int num = normalizePageNum(pageNum);
        int size = normalizePageSize(pageSize);
        PageHelper.startPage(num, size);
        List<AccountListVO> list = accountMapper.selectMine(sellerId, conditionStatus);
        PageInfo<AccountListVO> pageInfo = new PageInfo<>(list);
        accountListEnricher.enrich(list);
        return PageResult.of(list, pageInfo.getTotal(), num, size, Function.identity());
    }

    @Override
    public List<AccountListVO> hot(Integer limit) {
        int size = (limit == null || limit <= 0) ? DEFAULT_HOT_LIMIT : Math.min(limit, MAX_HOT_LIMIT);
        List<AccountListVO> list = accountMapper.selectHot(size);
        accountListEnricher.enrich(list);
        return list;
    }

    @Override
    public AccountStatisticsVO statistics() {
        UserContext.requireAdmin();
        AccountStatisticsVO statistics = accountMapper.selectStatistics();
        if (statistics == null) {
            statistics = new AccountStatisticsVO();
        }
        statistics.setGameCounts(accountMapper.selectGameCounts());
        return statistics;
    }

    /* ============================== 内部接口（供订单服务调用） ============================== */

    @Override
    public AccountInternalVO internalGet(Long id) {
        AccountInternalVO internalVO = accountMapper.selectInternalById(id);
        if (internalVO == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        String nickname = accountListEnricher.resolveNickname(internalVO.getSellerId());
        internalVO.setSellerName(StringUtils.hasText(nickname) ? nickname : "用户" + internalVO.getSellerId());
        return internalVO;
    }

    @Override
    public boolean lock(Long id, String orderNo) {
        requireOrderNo(orderNo);
        int rows = accountMapper.lock(id, orderNo);
        log.info("[ZLF-商品服务] 锁定账号商品 accountId={} orderNo={} success={}", id, orderNo, rows > 0);
        return rows > 0;
    }

    @Override
    public boolean unlock(Long id, String orderNo) {
        requireOrderNo(orderNo);
        int rows = accountMapper.unlock(id, orderNo);
        log.info("[ZLF-商品服务] 解锁账号商品 accountId={} orderNo={} success={}", id, orderNo, rows > 0);
        return rows > 0;
    }

    @Override
    public boolean sold(Long id, String orderNo) {
        requireOrderNo(orderNo);
        int rows = accountMapper.sold(id, orderNo);
        log.info("[ZLF-商品服务] 确认账号商品售出 accountId={} orderNo={} success={}", id, orderNo, rows > 0);
        return rows > 0;
    }

    @Override
    public void rating(Long id, AccountRatingDTO dto) {
        if (dto == null || dto.getRating() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评分不能为空");
        }
        BigDecimal rating = dto.getRating();
        if (rating.compareTo(BigDecimal.ONE) < 0 || rating.compareTo(MAX_RATING) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评分必须在 1~5 之间");
        }
        getExistingAccount(id);
        accountMapper.updateRating(id, rating);
        log.info("[ZLF-商品服务] 同步账号评分 accountId={} rating={} orderNo={}", id, rating, dto.getOrderNo());
    }

    /* ============================== 私有辅助方法 ============================== */

    /**
     * 跨服务校验卖家：存在且 status=1，否则返回 4001。
     */
    private void validateSeller(Long sellerId) {
        UserValidateVO user;
        try {
            Result<UserValidateVO> result = userFeignClient.validate(sellerId);
            if (result == null || !result.isSuccess() || result.getData() == null) {
                throw new BusinessException(ResultCode.REMOTE_USER_VALIDATE_FAIL, "卖家账号不可用");
            }
            user = result.getData();
        } catch (FeignException e) {
            log.warn("[ZLF-商品服务] 调用用户服务校验卖家失败 sellerId={} reason={}", sellerId, e.getMessage());
            throw new BusinessException(ResultCode.REMOTE_USER_VALIDATE_FAIL, "卖家账号校验失败，请稍后重试");
        }
        if (!Boolean.TRUE.equals(user.getValid()) || !Integer.valueOf(USER_STATUS_ENABLED).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.REMOTE_USER_VALIDATE_FAIL, "卖家账号不可用");
        }
    }

    /**
     * 校验价格与交易类型是否匹配。
     */
    private void validateTradeAndPrice(String tradeType, BigDecimal salePrice, BigDecimal rentPrice, BigDecimal deposit) {
        if (!StringUtils.hasText(tradeType) || !ALLOWED_TRADE_TYPES.contains(tradeType)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "交易类型不合法，必须是 SALE / RENT / BOTH");
        }
        BigDecimal sale = nullToZero(salePrice);
        BigDecimal rent = nullToZero(rentPrice);
        BigDecimal dep = nullToZero(deposit);
        if (sale.signum() < 0 || rent.signum() < 0 || dep.signum() < 0) {
            throw new BusinessException(ResultCode.PRICE_ILLEGAL, "价格和押金不能为负数");
        }
        if (TRADE_TYPE_SALE.equals(tradeType) && sale.signum() <= 0) {
            throw new BusinessException(ResultCode.PRICE_ILLEGAL, "出售商品的价格必须大于 0");
        }
        if (TRADE_TYPE_RENT.equals(tradeType) && rent.signum() <= 0) {
            throw new BusinessException(ResultCode.PRICE_ILLEGAL, "出租商品的日租价格必须大于 0");
        }
        if (TRADE_TYPE_BOTH.equals(tradeType) && (sale.signum() <= 0 || rent.signum() <= 0)) {
            throw new BusinessException(ResultCode.PRICE_ILLEGAL, "出售兼出租商品的出售价格与日租价格都必须大于 0");
        }
    }

    /**
     * 校验外部链接（非空时必须以 http:// 或 https:// 开头）。
     *
     * @return 去除首尾空格后的链接；空值返回 null
     */
    private String validateExternalLink(String externalLink) {
        if (!StringUtils.hasText(externalLink)) {
            return null;
        }
        String link = externalLink.trim();
        String lower = link.toLowerCase();
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            throw new BusinessException(ResultCode.EXTERNAL_LINK_ILLEGAL);
        }
        return link;
    }

    /**
     * 校验游戏存在且为上架状态。
     */
    private GameInfoZlf requireOnSaleGame(Long gameId) {
        if (gameId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "游戏编号不能为空");
        }
        GameInfoZlf game = gameMapper.selectById(gameId);
        if (game == null) {
            throw new BusinessException(ResultCode.GAME_NOT_FOUND);
        }
        if (!Integer.valueOf(1).equals(game.getStatus())) {
            throw new BusinessException(ResultCode.GAME_NOT_ON_SALE);
        }
        return game;
    }

    /**
     * 查询存在且未删除的账号商品。
     */
    private GameAccountZlf getExistingAccount(Long id) {
        GameAccountZlf account = accountMapper.selectById(id);
        if (account == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        return account;
    }

    /**
     * 校验操作者是否为商品所有者。
     */
    private void checkOwner(GameAccountZlf account, Long currentUserId) {
        if (account.getSellerId() == null || !account.getSellerId().equals(currentUserId)) {
            throw new BusinessException(ResultCode.NOT_ACCOUNT_OWNER);
        }
    }

    /**
     * 同步写入图片明细表（自动去重、过滤空值）。
     */
    private void saveImages(Long accountId, List<String> images) {
        List<String> urls = ImageUtils.parse(ImageUtils.toJson(images));
        if (urls.isEmpty()) {
            return;
        }
        accountImageMapper.batchInsert(accountId, urls);
    }

    /**
     * 公开检索参数校验与默认值处理：默认只查在售；非在售状态仅管理员或本人可查。
     */
    private void applyPublicQueryRules(AccountQueryDTO query) {
        query.setKeyword(StringUtils.hasText(query.getKeyword()) ? query.getKeyword().trim() : null);
        query.setPlatform(StringUtils.hasText(query.getPlatform()) ? query.getPlatform().trim() : null);
        query.setTradeType(StringUtils.hasText(query.getTradeType()) ? query.getTradeType().trim() : null);

        String sortBy = StringUtils.hasText(query.getSortBy()) ? query.getSortBy().trim() : "latest";
        if (!ALLOWED_SORT_TYPES.contains(sortBy)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "sortBy 参数不合法（latest/priceAsc/priceDesc/hot）");
        }
        query.setSortBy(sortBy);

        if (query.getTradeType() != null && !ALLOWED_TRADE_TYPES.contains(query.getTradeType())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "tradeType 参数不合法（SALE/RENT/BOTH）");
        }
        if (query.getMinPrice() != null && query.getMinPrice().signum() < 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "minPrice 不能为负数");
        }
        if (query.getMaxPrice() != null && query.getMaxPrice().signum() < 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "maxPrice 不能为负数");
        }
        if (query.getMinPrice() != null && query.getMaxPrice() != null
                && query.getMinPrice().compareTo(query.getMaxPrice()) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "minPrice 不能大于 maxPrice");
        }

        String status = StringUtils.hasText(query.getStatus()) ? query.getStatus().trim() : ACCOUNT_STATUS_ON_SALE;
        if (!ALLOWED_STATUS.contains(status)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "status 参数不合法");
        }
        if (!ACCOUNT_STATUS_ON_SALE.equals(status)) {
            Long currentUserId = UserContext.getUserIdOrNull();
            if (currentUserId == null) {
                throw new BusinessException(ResultCode.UNAUTHORIZED, "查询非在售商品需要先登录");
            }
            if (!UserContext.isAdmin()) {
                // 普通用户只能查询自己发布的非在售商品
                query.setSellerId(currentUserId);
            }
        }
        query.setStatus(status);
    }

    /**
     * 校验订单编号。
     */
    private void requireOrderNo(String orderNo) {
        if (!StringUtils.hasText(orderNo)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "订单编号不能为空");
        }
    }

    /**
     * 分页页码默认值处理。
     */
    private int normalizePageNum(Integer pageNum) {
        return (pageNum == null || pageNum < 1) ? 1 : pageNum;
    }

    /**
     * 分页条数默认值与上限处理。
     */
    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    /**
     * null 金额转为 0。
     */
    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
