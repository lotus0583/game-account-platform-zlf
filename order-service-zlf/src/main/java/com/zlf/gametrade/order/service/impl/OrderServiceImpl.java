package com.zlf.gametrade.order.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zlf.gametrade.common.api.dto.AccountRatingDTO;
import com.zlf.gametrade.common.api.dto.CreditAdjustDTO;
import com.zlf.gametrade.common.api.dto.LockAccountDTO;
import com.zlf.gametrade.common.api.vo.AccountInternalVO;
import com.zlf.gametrade.common.api.vo.UserValidateVO;
import com.zlf.gametrade.common.constant.CommonConstants;
import com.zlf.gametrade.common.context.LoginUser;
import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.common.result.ResultCode;
import com.zlf.gametrade.common.util.IdUtils;
import com.zlf.gametrade.order.converter.OrderConverter;
import com.zlf.gametrade.order.dto.OrderCancelDTO;
import com.zlf.gametrade.order.dto.OrderCreateDTO;
import com.zlf.gametrade.order.dto.OrderPayDTO;
import com.zlf.gametrade.order.dto.OrderReviewDTO;
import com.zlf.gametrade.order.entity.OrderOperationLogZlf;
import com.zlf.gametrade.order.entity.TradeOrderZlf;
import com.zlf.gametrade.order.entity.TradeReviewZlf;
import com.zlf.gametrade.order.feign.ProductFeignClient;
import com.zlf.gametrade.order.feign.UserFeignClient;
import com.zlf.gametrade.order.mapper.OrderMapper;
import com.zlf.gametrade.order.mapper.OrderOperationLogMapper;
import com.zlf.gametrade.order.mapper.TradeReviewMapper;
import com.zlf.gametrade.order.service.NotificationService;
import com.zlf.gametrade.order.service.OrderService;
import com.zlf.gametrade.order.util.RemoteCallUtils;
import com.zlf.gametrade.order.vo.OrderDetailVO;
import com.zlf.gametrade.order.vo.OrderLogVO;
import com.zlf.gametrade.order.vo.OrderStatisticsVO;
import com.zlf.gametrade.order.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 订单业务实现（订单服务核心：跨服务协同 + 状态机 + 操作日志 + 站内通知）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * <p>跨服务调用与补偿说明：</p>
 * <ol>
 *     <li>下单：用户服务校验买家 → 商品服务查询商品 → 商品服务锁定 → 订单落库；
 *         锁定成功但订单保存失败时，在 catch 中调用商品服务解锁补偿并记录 COMPENSATE 日志；</li>
 *     <li>取消：先调用商品服务解锁（远程故障直接抛出，不产生“假成功”），再更新订单状态；
 *         解锁返回 false（账号已售出/状态异常）时记录告警，仍将订单置为已取消并在日志中记录补偿说明；</li>
 *     <li>确认：SALE 调用商品服务 sold、RENT 调用 unlock，成功后更新订单为 COMPLETED；</li>
 *     <li>评价：保存评价后同步卖家信用分（+2）与账号评分，远程失败只记录日志、不影响评价主流程。</li>
 * </ol>
 *
 * @author zlf
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    /** 默认模拟支付方式 */
    private static final String PAY_METHOD_MOCK = "MOCK";

    /** 订单查询角色 */
    private static final String QUERY_ROLE_ALL = "ALL";
    private static final String QUERY_ROLE_BUYER = "BUYER";
    private static final String QUERY_ROLE_SELLER = "SELLER";

    /** 分页默认值 */
    private static final int DEFAULT_PAGE_NUM = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    /** 租赁天数上下限 */
    private static final int MIN_RENT_DAYS = 1;
    private static final int MAX_RENT_DAYS = 365;

    /** 操作日志备注最大长度（DB varchar(200)） */
    private static final int MAX_REMARK_LENGTH = 200;

    /** 评价获得信用分奖励 */
    private static final int REVIEW_CREDIT_DELTA = 2;

    private final OrderMapper orderMapper;
    private final TradeReviewMapper tradeReviewMapper;
    private final OrderOperationLogMapper orderOperationLogMapper;
    private final NotificationService notificationService;
    private final UserFeignClient userFeignClient;
    private final ProductFeignClient productFeignClient;

    /* ======================================================================
     * 一、创建订单
     * ====================================================================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO createOrder(OrderCreateDTO dto) {
        if (dto == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "下单参数不能为空");
        }
        LoginUser loginUser = UserContext.requireLogin();
        Long buyerId = loginUser.getUserId();
        String tradeType = normalizeTradeType(dto.getTradeType());

        // 1. 校验买家有效性（跨服务：用户服务）
        UserValidateVO buyer = validateBuyer(buyerId);

        // 2. 查询账号商品快照（跨服务：商品服务）
        AccountInternalVO account = loadAccount(dto.getAccountId());
        validateAccountForOrder(account, buyerId, tradeType);

        // 3. 服务端计算订单金额（不信任客户端提交的金额）
        BigDecimal unitPrice;
        BigDecimal deposit;
        BigDecimal amount;
        int rentDays = 0;
        if (CommonConstants.TRADE_TYPE_SALE.equals(tradeType)) {
            unitPrice = requirePositivePrice(account.getSalePrice(), "账号出售价格");
            deposit = scale(BigDecimal.ZERO);
            amount = unitPrice;
        } else {
            rentDays = dto.getRentDays() == null ? 0 : dto.getRentDays();
            if (rentDays < MIN_RENT_DAYS || rentDays > MAX_RENT_DAYS) {
                throw new BusinessException(ResultCode.RENT_DAYS_ILLEGAL);
            }
            unitPrice = requirePositivePrice(account.getRentPrice(), "账号日租价格");
            deposit = scale(account.getDeposit());
            // 租赁金额 = 日租价 × 天数 + 押金
            amount = unitPrice.multiply(BigDecimal.valueOf(rentDays)).add(deposit)
                    .setScale(2, RoundingMode.HALF_UP);
        }

        // 4. 生成订单号并先锁定账号商品（成功才落库，保证同一商品不会产生多个有效订单）
        String orderNo = IdUtils.orderNo();
        Boolean locked = RemoteCallUtils.data("锁定账号商品",
                () -> productFeignClient.lock(account.getId(), new LockAccountDTO(orderNo)),
                ResultCode.REMOTE_ACCOUNT_LOCK_FAIL);
        if (!Boolean.TRUE.equals(locked)) {
            log.warn("[ZLF-订单] 账号商品 {} 锁定失败（已被锁定或售出），orderNo={}", account.getId(), orderNo);
            throw new BusinessException(ResultCode.ACCOUNT_LOCKED_OR_SOLD);
        }

        // 5. 组装订单并落库（锁定成功但保存异常时必须解锁补偿）
        TradeOrderZlf order = buildOrder(buyerId, buyer, account, tradeType, rentDays,
                orderNo, unitPrice, deposit, amount);
        try {
            orderMapper.insert(order);
            saveOperationLog(orderNo, buyerId, loginUser.getRole(), "CREATE", null,
                    CommonConstants.ORDER_STATUS_PENDING_PAYMENT, "创建订单并锁定账号商品");
        } catch (Exception e) {
            log.error("[ZLF-订单补偿] 订单 {} 保存失败，开始调用商品服务解锁账号商品 {} 补偿", orderNo, account.getId(), e);
            compensateUnlock(account.getId(), orderNo);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "订单创建失败，已释放账号商品锁定，请稍后重试");
        }

        // 6. 通知卖家（通知失败不影响订单创建结果）
        notifyUser(order.getSellerId(), "新订单通知",
                "您发布的账号《" + order.getAccountTitle() + "》收到新订单（" + orderNo + "），请及时关注交易进度。",
                "ORDER_CREATED", orderNo);
        log.info("[ZLF-订单] 创建成功 orderNo={} accountId={} buyerId={} sellerId={} tradeType={} amount={}",
                orderNo, order.getAccountId(), buyerId, order.getSellerId(), tradeType, amount);
        return OrderConverter.toVO(order);
    }

    /**
     * 跨服务校验买家：必须存在且 status=1。
     */
    private UserValidateVO validateBuyer(Long buyerId) {
        Result<UserValidateVO> result = RemoteCallUtils.execute("校验买家用户",
                () -> userFeignClient.validate(buyerId),
                ResultCode.REMOTE_USER_VALIDATE_FAIL, ResultCode.USER_NOT_FOUND);
        if (result == null) {
            throw new BusinessException(ResultCode.REMOTE_USER_VALIDATE_FAIL, "用户服务校验买家失败：远程响应为空");
        }
        if (!result.isSuccess()) {
            if (result.getCode() == ResultCode.USER_NOT_FOUND.getCode()) {
                throw new BusinessException(ResultCode.USER_NOT_FOUND, "买家用户不存在，无法下单");
            }
            throw new BusinessException(ResultCode.REMOTE_USER_VALIDATE_FAIL,
                    "用户服务校验买家失败：" + result.getMessage());
        }
        UserValidateVO user = result.getData();
        if (user == null) {
            throw new BusinessException(ResultCode.REMOTE_USER_VALIDATE_FAIL, "用户服务未返回买家校验结果");
        }
        if (user.getStatus() == null || user.getStatus() != CommonConstants.USER_STATUS_ENABLED
                || Boolean.FALSE.equals(user.getValid())) {
            log.warn("[ZLF-订单] 买家 {} 状态异常，禁止下单（status={} valid={}）",
                    buyerId, user.getStatus(), user.getValid());
            throw new BusinessException(ResultCode.USER_DISABLED, "买家账号已被禁用，无法创建订单");
        }
        return user;
    }

    /**
     * 跨服务查询账号商品，不存在时抛出 ACCOUNT_NOT_FOUND。
     */
    private AccountInternalVO loadAccount(Long accountId) {
        AccountInternalVO account = RemoteCallUtils.data("查询账号商品",
                () -> productFeignClient.getAccount(accountId),
                ResultCode.REMOTE_SERVICE_ERROR, ResultCode.ACCOUNT_NOT_FOUND);
        if (account == null || account.getId() == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        return account;
    }

    /**
     * 下单前商品校验：在售、非自己发布、交易方式匹配。
     */
    private void validateAccountForOrder(AccountInternalVO account, Long buyerId, String tradeType) {
        if (!CommonConstants.ACCOUNT_STATUS_ON_SALE.equals(account.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_ON_SALE,
                    "账号商品当前状态为 " + account.getStatus() + "，不在售，无法下单");
        }
        if (account.getSellerId() == null || Objects.equals(account.getSellerId(), buyerId)) {
            throw new BusinessException(ResultCode.CANNOT_BUY_SELF);
        }
        String accountTradeType = account.getTradeType();
        boolean supported = (CommonConstants.TRADE_TYPE_SALE.equals(tradeType)
                && (CommonConstants.TRADE_TYPE_SALE.equals(accountTradeType)
                || CommonConstants.TRADE_TYPE_BOTH.equals(accountTradeType)))
                || (CommonConstants.TRADE_TYPE_RENT.equals(tradeType)
                && (CommonConstants.TRADE_TYPE_RENT.equals(accountTradeType)
                || CommonConstants.TRADE_TYPE_BOTH.equals(accountTradeType)));
        if (!supported) {
            throw new BusinessException(ResultCode.TRADE_TYPE_NOT_SUPPORT,
                    "该账号商品不支持" + OrderConverter.tradeTypeText(tradeType) + "交易");
        }
    }

    /**
     * 组装订单实体（含商品快照与租赁日期）。
     */
    private TradeOrderZlf buildOrder(Long buyerId, UserValidateVO buyer, AccountInternalVO account,
                                     String tradeType, int rentDays, String orderNo,
                                     BigDecimal unitPrice, BigDecimal deposit, BigDecimal amount) {
        TradeOrderZlf order = new TradeOrderZlf();
        order.setOrderNo(orderNo);
        order.setBuyerId(buyerId);
        order.setSellerId(account.getSellerId());
        order.setAccountId(account.getId());
        order.setAccountTitle(account.getTitle());
        order.setGameName(account.getGameName());
        order.setTradeType(tradeType);
        order.setRentDays(rentDays);
        order.setUnitPrice(unitPrice);
        order.setDeposit(deposit);
        order.setAmount(amount);
        order.setStatus(CommonConstants.ORDER_STATUS_PENDING_PAYMENT);
        order.setBuyerName(firstNonBlank(buyer.getUsername(), buyer.getNickname(), String.valueOf(buyerId)));
        order.setSellerName(firstNonBlank(account.getSellerName(), null, String.valueOf(account.getSellerId())));
        if (CommonConstants.TRADE_TYPE_RENT.equals(tradeType)) {
            LocalDate startDate = LocalDate.now();
            order.setRentStartDate(startDate);
            order.setRentEndDate(startDate.plusDays(rentDays));
        }
        order.setCreateTime(LocalDateTime.now());
        return order;
    }

    /**
     * 下单锁定成功但订单保存失败时的解锁补偿（尽力而为，失败需人工核对并记录 ERROR 日志）。
     */
    private void compensateUnlock(Long accountId, String orderNo) {
        try {
            Boolean unlocked = RemoteCallUtils.data("补偿解锁账号商品",
                    () -> productFeignClient.unlock(accountId, new LockAccountDTO(orderNo)),
                    ResultCode.REMOTE_SERVICE_ERROR);
            log.warn("[ZLF-订单补偿] 订单 {} 保存失败，已调用商品服务解锁账号商品 {}，解锁结果={}",
                    orderNo, accountId, unlocked);
        } catch (Exception e) {
            log.error("[ZLF-订单补偿失败] 订单 {} 保存失败后解锁补偿失败，账号商品 {} 可能仍处于锁定状态，需人工核对",
                    orderNo, accountId, e);
        }
        try {
            saveOperationLog(orderNo, null, "SYSTEM", "COMPENSATE", null, null,
                    "订单保存异常，已调用商品服务解锁补偿（账号商品 " + accountId + "）");
        } catch (Exception e) {
            log.warn("[ZLF-订单补偿] 记录补偿操作日志失败 orderNo={}：{}", orderNo, e.getMessage());
        }
    }

    /* ======================================================================
     * 二、支付 / 取消 / 确认
     * ====================================================================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void payOrder(Long id, OrderPayDTO dto) {
        LoginUser loginUser = UserContext.requireLogin();
        Long userId = loginUser.getUserId();
        TradeOrderZlf order = requireOrder(id);
        if (!userId.equals(order.getBuyerId())) {
            throw new BusinessException(ResultCode.ORDER_NOT_OWNER, "只有买家本人可以支付该订单");
        }
        if (!CommonConstants.ORDER_STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ILLEGAL,
                    "订单当前状态为 " + OrderConverter.statusText(order.getStatus()) + "，只有待付款订单可以支付");
        }
        String payMethod = resolvePayMethod(dto);
        LocalDateTime payTime = LocalDateTime.now();
        int rows = orderMapper.updatePayInfo(id, CommonConstants.ORDER_STATUS_PAID, payMethod, payTime);
        if (rows == 0) {
            log.warn("[ZLF-订单] 订单 {} 支付失败：状态已被并发变更", order.getOrderNo());
            throw new BusinessException(ResultCode.ORDER_STATUS_ILLEGAL, "订单状态已变更，支付失败，请刷新后重试");
        }
        saveOperationLog(order.getOrderNo(), userId, loginUser.getRole(), "PAY",
                CommonConstants.ORDER_STATUS_PENDING_PAYMENT, CommonConstants.ORDER_STATUS_PAID,
                "模拟支付成功，支付方式：" + payMethod);
        notifyUser(order.getSellerId(), "订单支付成功通知",
                "订单 " + order.getOrderNo() + " 买家已完成付款，请及时与买家完成账号交接。",
                "ORDER_PAID", order.getOrderNo());
        log.info("[ZLF-订单] 支付成功 orderNo={} userId={} payMethod={}", order.getOrderNo(), userId, payMethod);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long id, OrderCancelDTO dto) {
        LoginUser loginUser = UserContext.requireLogin();
        Long userId = loginUser.getUserId();
        TradeOrderZlf order = requireOrder(id);
        boolean buyerSide = userId.equals(order.getBuyerId());
        boolean sellerSide = userId.equals(order.getSellerId());
        if (!buyerSide && !sellerSide) {
            throw new BusinessException(ResultCode.ORDER_NOT_OWNER, "只有买家或卖家可以取消该订单");
        }
        String beforeStatus = order.getStatus();
        if (!CommonConstants.ORDER_STATUS_PENDING_PAYMENT.equals(beforeStatus)
                && !CommonConstants.ORDER_STATUS_PAID.equals(beforeStatus)) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ILLEGAL,
                    "订单当前状态为 " + OrderConverter.statusText(beforeStatus) + "，不允许取消");
        }
        String cancelReason = resolveCancelReason(dto, buyerSide);

        // 先调用商品服务解锁（远程异常直接抛出，绝不产生“假成功”）
        Boolean unlocked = RemoteCallUtils.data("解锁账号商品",
                () -> productFeignClient.unlock(order.getAccountId(), new LockAccountDTO(order.getOrderNo())),
                ResultCode.REMOTE_SERVICE_ERROR);
        String unlockRemark = "";
        if (!Boolean.TRUE.equals(unlocked)) {
            log.warn("[ZLF-订单告警] 取消订单 {} 时商品服务解锁账号 {} 返回 false，"
                    + "账号可能已售出或状态异常，订单仍置为已取消并记录补偿说明", order.getOrderNo(), order.getAccountId());
            unlockRemark = "；补偿说明：商品服务解锁返回 false（账号可能已售出或状态异常），需人工核对账号状态";
        }

        int rows = orderMapper.updateCancelInfo(id, CommonConstants.ORDER_STATUS_CANCELLED, cancelReason);
        if (rows == 0) {
            log.warn("[ZLF-订单] 订单 {} 取消失败：状态已被并发变更", order.getOrderNo());
            throw new BusinessException(ResultCode.ORDER_STATUS_ILLEGAL, "订单状态已变更，取消失败，请刷新后重试");
        }
        saveOperationLog(order.getOrderNo(), userId, loginUser.getRole(), "CANCEL",
                beforeStatus, CommonConstants.ORDER_STATUS_CANCELLED, "订单取消：" + cancelReason + unlockRemark);

        Long targetUserId = buyerSide ? order.getSellerId() : order.getBuyerId();
        String actor = buyerSide ? "买家" : "卖家";
        notifyUser(targetUserId, "订单已取消通知",
                "订单 " + order.getOrderNo() + " 已被" + actor + "取消，原因：" + cancelReason + "。"
                        + (Boolean.TRUE.equals(unlocked) ? "账号商品已恢复在售。" : "账号状态同步异常，请人工核对。"),
                "ORDER_CANCELLED", order.getOrderNo());
        log.info("[ZLF-订单] 取消成功 orderNo={} userId={} buyerSide={} unlocked={}",
                order.getOrderNo(), userId, buyerSide, unlocked);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmOrder(Long id) {
        LoginUser loginUser = UserContext.requireLogin();
        Long userId = loginUser.getUserId();
        TradeOrderZlf order = requireOrder(id);
        boolean buyerSide = userId.equals(order.getBuyerId());
        boolean sellerSide = userId.equals(order.getSellerId());
        if (!buyerSide && !sellerSide) {
            throw new BusinessException(ResultCode.ORDER_NOT_OWNER, "只有买家或卖家可以确认该订单");
        }
        String beforeStatus = order.getStatus();
        if (!CommonConstants.ORDER_STATUS_PENDING_PAYMENT.equals(beforeStatus)
                && !CommonConstants.ORDER_STATUS_PAID.equals(beforeStatus)) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ILLEGAL,
                    "订单当前状态为 " + OrderConverter.statusText(beforeStatus) + "，不允许确认交易");
        }
        boolean saleOrder = CommonConstants.TRADE_TYPE_SALE.equals(order.getTradeType());

        // 先同步商品服务状态：购买 -> 售出（SOLD），租赁 -> 解锁恢复在售（ON_SALE）
        Boolean synced;
        String syncRemark;
        if (saleOrder) {
            synced = RemoteCallUtils.data("确认账号商品售出",
                    () -> productFeignClient.sold(order.getAccountId(), new LockAccountDTO(order.getOrderNo())),
                    ResultCode.REMOTE_SERVICE_ERROR);
            syncRemark = "购买交易确认完成，账号商品已售出";
        } else {
            synced = RemoteCallUtils.data("解锁账号商品",
                    () -> productFeignClient.unlock(order.getAccountId(), new LockAccountDTO(order.getOrderNo())),
                    ResultCode.REMOTE_SERVICE_ERROR);
            syncRemark = "租赁交易确认完成，账号商品已解锁恢复在售";
        }
        if (!Boolean.TRUE.equals(synced)) {
            log.warn("[ZLF-订单告警] 确认订单 {} 时商品服务状态同步返回 false，账号商品 {}，订单仍置为已完成并记录说明",
                    order.getOrderNo(), order.getAccountId());
            syncRemark += "；注意：商品服务状态同步返回 false，需人工核对账号状态";
        }

        LocalDateTime now = LocalDateTime.now();
        int rows = orderMapper.updateFinishInfo(id, CommonConstants.ORDER_STATUS_COMPLETED, now, now, PAY_METHOD_MOCK);
        if (rows == 0) {
            log.error("[ZLF-订单告警] 订单 {} 确认交易时状态已被并发变更，商品状态已同步，需人工核对",
                    order.getOrderNo());
            throw new BusinessException(ResultCode.ORDER_STATUS_ILLEGAL, "订单状态已变更，确认失败，请刷新后重试");
        }
        String remark = syncRemark;
        if (CommonConstants.ORDER_STATUS_PENDING_PAYMENT.equals(beforeStatus)) {
            remark += "；原订单未支付，已自动补记模拟支付信息（payMethod=MOCK）";
        }
        saveOperationLog(order.getOrderNo(), userId, loginUser.getRole(), "CONFIRM",
                beforeStatus, CommonConstants.ORDER_STATUS_COMPLETED, remark);

        Long targetUserId = buyerSide ? order.getSellerId() : order.getBuyerId();
        String actor = buyerSide ? "买家" : "卖家";
        notifyUser(targetUserId, "交易完成通知",
                "订单 " + order.getOrderNo() + " 已由" + actor + "确认完成，交易金额 " + order.getAmount() + " 元。",
                "ORDER_COMPLETED", order.getOrderNo());
        log.info("[ZLF-订单] 确认交易成功 orderNo={} userId={} saleOrder={} synced={}",
                order.getOrderNo(), userId, saleOrder, synced);
    }

    /* ======================================================================
     * 三、评价
     * ====================================================================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewOrder(Long id, OrderReviewDTO dto) {
        if (dto == null || dto.getRating() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评分不能为空");
        }
        if (dto.getRating() < 1 || dto.getRating() > 5) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评分必须在 1~5 之间");
        }
        LoginUser loginUser = UserContext.requireLogin();
        Long userId = loginUser.getUserId();
        TradeOrderZlf order = requireOrder(id);
        if (!userId.equals(order.getBuyerId())) {
            throw new BusinessException(ResultCode.ORDER_NOT_OWNER, "只有买家可以评价该订单");
        }
        if (!CommonConstants.ORDER_STATUS_COMPLETED.equals(order.getStatus())) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ILLEGAL,
                    "订单当前状态为 " + OrderConverter.statusText(order.getStatus()) + "，只有已完成订单可以评价");
        }
        if (tradeReviewMapper.selectByOrderNo(order.getOrderNo()) != null) {
            throw new BusinessException(ResultCode.ORDER_ALREADY_REVIEWED);
        }

        TradeReviewZlf review = new TradeReviewZlf();
        review.setOrderNo(order.getOrderNo());
        review.setAccountId(order.getAccountId());
        review.setReviewerId(userId);
        review.setTargetUserId(order.getSellerId());
        review.setRating(dto.getRating());
        review.setContent(dto.getContent());
        review.setAnonymous(Boolean.TRUE.equals(dto.getAnonymous()) ? 1 : 0);
        review.setCreateTime(LocalDateTime.now());
        try {
            tradeReviewMapper.insert(review);
        } catch (DuplicateKeyException e) {
            // trade_review_zlf 唯一键 uk_review_order_zlf 兜底保证一单一评
            log.warn("[ZLF-订单] 订单 {} 重复评价被唯一键拦截", order.getOrderNo());
            throw new BusinessException(ResultCode.ORDER_ALREADY_REVIEWED);
        }

        // 评价后 +2 信用分（非关键调用，失败只记日志）
        RemoteCallUtils.quiet("增加卖家信用分", () -> userFeignClient.adjustCredit(
                new CreditAdjustDTO(order.getSellerId(), REVIEW_CREDIT_DELTA,
                        "订单 " + order.getOrderNo() + " 交易完成并获得买家评价", order.getOrderNo())));
        // 同步账号评分（非关键调用，失败只记日志）
        BigDecimal rating = BigDecimal.valueOf(dto.getRating());
        RemoteCallUtils.quiet("同步账号商品评分", () -> productFeignClient.rating(
                order.getAccountId(), new AccountRatingDTO(rating, order.getOrderNo())));

        saveOperationLog(order.getOrderNo(), userId, loginUser.getRole(), "REVIEW",
                CommonConstants.ORDER_STATUS_COMPLETED, CommonConstants.ORDER_STATUS_COMPLETED,
                "买家评价：" + dto.getRating() + " 星" + (dto.getContent() == null ? "" : "，" + dto.getContent()));
        notifyUser(order.getSellerId(), "收到新评价通知",
                "订单 " + order.getOrderNo() + " 已收到买家评价：" + dto.getRating() + " 星。",
                "REVIEW", order.getOrderNo());
        log.info("[ZLF-订单] 评价成功 orderNo={} buyerId={} rating={}", order.getOrderNo(), userId, dto.getRating());
    }

    /* ======================================================================
     * 四、查询与统计
     * ====================================================================== */

    @Override
    public OrderDetailVO getOrderDetail(Long id) {
        TradeOrderZlf order = loadVisibleOrder(id);
        List<OrderLogVO> logs = orderOperationLogMapper.selectByOrderNo(order.getOrderNo()).stream()
                .map(OrderConverter::toLogVO)
                .toList();
        boolean reviewed = tradeReviewMapper.selectByOrderNo(order.getOrderNo()) != null;
        return OrderConverter.toDetailVO(order, logs, reviewed);
    }

    @Override
    public PageResult<OrderVO> pageOrders(Integer pageNum, Integer pageSize, String role,
                                          String status, String keyword) {
        Long userId = UserContext.requireUserId();
        String queryRole = normalizeQueryRole(role);
        int num = pageNum == null || pageNum < 1 ? DEFAULT_PAGE_NUM : pageNum;
        int size = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        PageHelper.startPage(num, size);
        List<TradeOrderZlf> list = orderMapper.selectPage(userId, queryRole, trimToNull(status), trimToNull(keyword));
        PageInfo<TradeOrderZlf> pageInfo = new PageInfo<>(list);
        return PageResult.of(pageInfo.getList(), pageInfo.getTotal(), pageInfo.getPageNum(),
                pageInfo.getPageSize(), OrderConverter::toVO);
    }

    @Override
    public OrderStatisticsVO statistics() {
        UserContext.requireAdmin();
        OrderStatisticsVO statistics = orderMapper.selectStatistics();
        if (statistics == null) {
            statistics = new OrderStatisticsVO();
        }
        return statistics.fillDefault();
    }

    @Override
    public List<OrderLogVO> listOrderLogs(Long id) {
        TradeOrderZlf order = loadVisibleOrder(id);
        return orderOperationLogMapper.selectByOrderNo(order.getOrderNo()).stream()
                .map(OrderConverter::toLogVO)
                .toList();
    }

    /* ======================================================================
     * 五、内部辅助方法
     * ====================================================================== */

    /**
     * 查询订单，不存在抛出 ORDER_NOT_FOUND。
     */
    private TradeOrderZlf requireOrder(Long id) {
        TradeOrderZlf order = id == null ? null : orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    /**
     * 查询订单并校验可见性：买家/卖家/管理员可见。
     */
    private TradeOrderZlf loadVisibleOrder(Long id) {
        Long userId = UserContext.requireUserId();
        TradeOrderZlf order = requireOrder(id);
        if (!UserContext.isAdmin()
                && !userId.equals(order.getBuyerId())
                && !userId.equals(order.getSellerId())) {
            throw new BusinessException(ResultCode.ORDER_NOT_OWNER);
        }
        return order;
    }

    /**
     * 写入订单操作日志。
     */
    private void saveOperationLog(String orderNo, Long operatorId, String operatorRole, String action,
                                  String beforeStatus, String afterStatus, String remark) {
        OrderOperationLogZlf operationLog = new OrderOperationLogZlf();
        operationLog.setOrderNo(orderNo);
        operationLog.setOperatorId(operatorId);
        operationLog.setOperatorRole(operatorRole);
        operationLog.setAction(action);
        operationLog.setBeforeStatus(beforeStatus);
        operationLog.setAfterStatus(afterStatus);
        operationLog.setRemark(trimToMaxLength(remark, MAX_REMARK_LENGTH));
        operationLog.setCreateTime(LocalDateTime.now());
        orderOperationLogMapper.insert(operationLog);
    }

    /**
     * 发送站内通知（失败不影响业务主流程，仅记录日志）。
     */
    private void notifyUser(Long userId, String title, String content, String type, String orderNo) {
        if (userId == null) {
            return;
        }
        try {
            notificationService.sendNotification(userId, title, content, type, orderNo);
        } catch (Exception e) {
            log.warn("[ZLF-订单通知] 站内通知发送失败 userId={} type={} orderNo={}：{}",
                    userId, type, orderNo, e.getMessage(), e);
        }
    }

    /**
     * 交易类型规范化：仅支持 SALE / RENT。
     */
    private String normalizeTradeType(String tradeType) {
        if (tradeType == null || tradeType.isBlank()) {
            throw new BusinessException(ResultCode.TRADE_TYPE_NOT_SUPPORT);
        }
        String type = tradeType.trim().toUpperCase(Locale.ROOT);
        if (!CommonConstants.TRADE_TYPE_SALE.equals(type) && !CommonConstants.TRADE_TYPE_RENT.equals(type)) {
            throw new BusinessException(ResultCode.TRADE_TYPE_NOT_SUPPORT,
                    "交易类型仅支持 SALE（购买）或 RENT（租赁）");
        }
        return type;
    }

    /**
     * 查询角色规范化：BUYER / SELLER / ALL，默认 ALL。
     */
    private String normalizeQueryRole(String role) {
        if (role == null || role.isBlank()) {
            return QUERY_ROLE_ALL;
        }
        String value = role.trim().toUpperCase(Locale.ROOT);
        if (!QUERY_ROLE_BUYER.equals(value) && !QUERY_ROLE_SELLER.equals(value) && !QUERY_ROLE_ALL.equals(value)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "role 仅支持 BUYER / SELLER / ALL");
        }
        return value;
    }

    /**
     * 解析支付方式，默认 MOCK。
     */
    private String resolvePayMethod(OrderPayDTO dto) {
        if (dto == null || dto.getPayMethod() == null || dto.getPayMethod().isBlank()) {
            return PAY_METHOD_MOCK;
        }
        return dto.getPayMethod().trim().toUpperCase(Locale.ROOT);
    }

    /**
     * 解析取消原因，默认按操作方生成。
     */
    private String resolveCancelReason(OrderCancelDTO dto, boolean buyerSide) {
        if (dto == null || dto.getCancelReason() == null || dto.getCancelReason().isBlank()) {
            return buyerSide ? "买家取消订单" : "卖家取消订单";
        }
        return trimToMaxLength(dto.getCancelReason().trim(), MAX_REMARK_LENGTH);
    }

    /**
     * 价格必须大于 0，并按 2 位小数处理。
     */
    private BigDecimal requirePositivePrice(BigDecimal price, String label) {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ResultCode.PRICE_ILLEGAL, label + "不合法，无法下单");
        }
        return price.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 金额保留 2 位小数，null 视为 0。
     */
    private BigDecimal scale(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 取第一个非空白字符串。
     */
    private String firstNonBlank(String first, String second, String third) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return third;
    }

    /**
     * 去空白，空白返回 null。
     */
    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /**
     * 截断字符串到指定长度。
     */
    private String trimToMaxLength(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
