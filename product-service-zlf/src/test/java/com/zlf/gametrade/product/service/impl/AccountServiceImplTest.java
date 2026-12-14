package com.zlf.gametrade.product.service.impl;

import com.zlf.gametrade.common.api.dto.AccountRatingDTO;
import com.zlf.gametrade.common.api.vo.UserValidateVO;
import com.zlf.gametrade.common.constant.CommonConstants;
import com.zlf.gametrade.common.context.LoginUser;
import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.common.result.ResultCode;
import com.zlf.gametrade.product.dto.AccountAuditDTO;
import com.zlf.gametrade.product.dto.AccountCreateDTO;
import com.zlf.gametrade.product.dto.AccountUpdateDTO;
import com.zlf.gametrade.product.entity.AccountFavoriteZlf;
import com.zlf.gametrade.product.entity.GameAccountZlf;
import com.zlf.gametrade.product.entity.GameInfoZlf;
import com.zlf.gametrade.product.feign.UserFeignClient;
import com.zlf.gametrade.product.mapper.AccountImageMapper;
import com.zlf.gametrade.product.mapper.AccountMapper;
import com.zlf.gametrade.product.mapper.FavoriteMapper;
import com.zlf.gametrade.product.mapper.GameMapper;
import com.zlf.gametrade.product.service.support.AccountListEnricher;
import com.zlf.gametrade.product.vo.AccountDetailVO;
import com.zlf.gametrade.product.vo.AccountVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 账号商品业务实现单元测试（商品服务）。
 *
 * <p>覆盖发布/价格/链接校验、非本人修改、审核通过、条件锁定、解锁只释放本订单、上下架规则、
 * 详情浏览量与收藏状态、评分同步等核心用例；使用 Mockito 模拟 Mapper 与 Feign，不启动 Spring 上下文。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AccountServiceImplTest {

    private static final Long SELLER_ID = 2L;

    private static final String ORDER_NO = "ZG20260106100000000001";

    @Mock
    private AccountMapper accountMapper;

    @Mock
    private GameMapper gameMapper;

    @Mock
    private AccountImageMapper accountImageMapper;

    @Mock
    private FavoriteMapper favoriteMapper;

    @Mock
    private UserFeignClient userFeignClient;

    @Mock
    private AccountListEnricher accountListEnricher;

    @InjectMocks
    private AccountServiceImpl accountService;

    @BeforeEach
    void setUp() {
        loginAs(SELLER_ID, "seller01", "USER");
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    /* ============================== 发布 ============================== */

    @Test
    @DisplayName("合法发布：卖家有效、价格匹配，商品初始状态为 WAIT_AUDIT 且分类来自游戏")
    void publish_shouldSaveWaitAuditAccount() {
        when(userFeignClient.validate(SELLER_ID)).thenReturn(Result.ok(validSeller("王者账号卖家")));
        when(gameMapper.selectById(1L)).thenReturn(game(1L, 1L, 1));
        when(accountMapper.insert(any(GameAccountZlf.class))).thenAnswer(invocation -> {
            GameAccountZlf saved = invocation.getArgument(0);
            saved.setId(1001L);
            return 1;
        });

        AccountVO result = accountService.publish(createDTO());

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1001L);
        assertThat(result.getStatus()).isEqualTo(CommonConstants.ACCOUNT_STATUS_WAIT_AUDIT);
        assertThat(result.getAuditStatus()).isEqualTo(CommonConstants.AUDIT_WAIT);

        ArgumentCaptor<GameAccountZlf> captor = ArgumentCaptor.forClass(GameAccountZlf.class);
        verify(accountMapper).insert(captor.capture());
        GameAccountZlf saved = captor.getValue();
        assertThat(saved.getListingNo()).startsWith("ZL");
        assertThat(saved.getSellerId()).isEqualTo(SELLER_ID);
        assertThat(saved.getGameId()).isEqualTo(1L);
        assertThat(saved.getCategoryId()).isEqualTo(1L);
        assertThat(saved.getStatus()).isEqualTo(CommonConstants.ACCOUNT_STATUS_WAIT_AUDIT);
        assertThat(saved.getAuditStatus()).isEqualTo(CommonConstants.AUDIT_WAIT);
        assertThat(saved.getRating()).isEqualByComparingTo("5.00");
        assertThat(saved.getDeleted()).isZero();
        verify(accountImageMapper).batchInsert(eq(1001L), argThat(images -> images.size() == 2));
    }

    @Test
    @DisplayName("发布失败：负数价格返回 2004（PRICE_ILLEGAL），不落库")
    void publish_withNegativePrice_shouldFail() {
        when(userFeignClient.validate(SELLER_ID)).thenReturn(Result.ok(validSeller("卖家")));
        AccountCreateDTO dto = createDTO();
        dto.setTradeType(CommonConstants.TRADE_TYPE_SALE);
        dto.setSalePrice(new BigDecimal("-1.00"));

        BusinessException ex = catchThrowableOfType(() -> accountService.publish(dto), BusinessException.class);

        assertThat(ex).isNotNull();
        assertThat(ex.getCode()).isEqualTo(ResultCode.PRICE_ILLEGAL.getCode());
        verify(accountMapper, never()).insert(any(GameAccountZlf.class));
    }

    @Test
    @DisplayName("发布失败：交易类型与价格不匹配返回 2004（SALE 但出售价为 0）")
    void publish_whenPriceNotMatchTradeType_shouldFail() {
        when(userFeignClient.validate(SELLER_ID)).thenReturn(Result.ok(validSeller("卖家")));
        AccountCreateDTO dto = createDTO();
        dto.setTradeType(CommonConstants.TRADE_TYPE_SALE);
        dto.setSalePrice(BigDecimal.ZERO);
        dto.setRentPrice(new BigDecimal("58.00"));

        BusinessException ex = catchThrowableOfType(() -> accountService.publish(dto), BusinessException.class);

        assertThat(ex).isNotNull();
        assertThat(ex.getCode()).isEqualTo(ResultCode.PRICE_ILLEGAL.getCode());
        verify(accountMapper, never()).insert(any(GameAccountZlf.class));
    }

    @Test
    @DisplayName("发布失败：外部链接不是 http(s) 开头返回 2011（EXTERNAL_LINK_ILLEGAL）")
    void publish_withIllegalExternalLink_shouldFail() {
        when(userFeignClient.validate(SELLER_ID)).thenReturn(Result.ok(validSeller("卖家")));
        AccountCreateDTO dto = createDTO();
        dto.setExternalLink("ftp://www.5173.com/item/1");

        BusinessException ex = catchThrowableOfType(() -> accountService.publish(dto), BusinessException.class);

        assertThat(ex).isNotNull();
        assertThat(ex.getCode()).isEqualTo(ResultCode.EXTERNAL_LINK_ILLEGAL.getCode());
        verify(accountMapper, never()).insert(any(GameAccountZlf.class));
    }

    @Test
    @DisplayName("发布失败：卖家被禁用时返回 4001（REMOTE_USER_VALIDATE_FAIL）")
    void publish_whenSellerDisabled_shouldFail() {
        UserValidateVO disabled = validSeller("被禁用卖家");
        disabled.setValid(false);
        disabled.setStatus(0);
        when(userFeignClient.validate(SELLER_ID)).thenReturn(Result.ok(disabled));

        BusinessException ex = catchThrowableOfType(() -> accountService.publish(createDTO()), BusinessException.class);

        assertThat(ex).isNotNull();
        assertThat(ex.getCode()).isEqualTo(ResultCode.REMOTE_USER_VALIDATE_FAIL.getCode());
        verify(accountMapper, never()).insert(any(GameAccountZlf.class));
    }

    /* ============================== 修改 ============================== */

    @Test
    @DisplayName("修改失败：非本人修改返回 2003（NOT_ACCOUNT_OWNER）")
    void update_whenNotOwner_shouldFail() {
        loginAs(3L, "seller02", "USER");
        when(accountMapper.selectById(1L)).thenReturn(
                account(1L, 2L, CommonConstants.ACCOUNT_STATUS_WAIT_AUDIT));

        BusinessException ex = catchThrowableOfType(() -> accountService.update(1L, updateDTO()), BusinessException.class);

        assertThat(ex).isNotNull();
        assertThat(ex.getCode()).isEqualTo(ResultCode.NOT_ACCOUNT_OWNER.getCode());
        verify(accountMapper, never()).updateById(any(GameAccountZlf.class));
    }

    @Test
    @DisplayName("修改成功：本人修改后重置为 WAIT_AUDIT + auditStatus=WAIT")
    void update_shouldResetToWaitAudit() {
        when(accountMapper.selectById(1L)).thenReturn(
                account(1L, SELLER_ID, CommonConstants.ACCOUNT_STATUS_OFFLINE));
        when(accountMapper.updateById(any(GameAccountZlf.class))).thenReturn(1);

        AccountVO result = accountService.update(1L, updateDTO());

        assertThat(result.getStatus()).isEqualTo(CommonConstants.ACCOUNT_STATUS_WAIT_AUDIT);
        assertThat(result.getAuditStatus()).isEqualTo(CommonConstants.AUDIT_WAIT);
        ArgumentCaptor<GameAccountZlf> captor = ArgumentCaptor.forClass(GameAccountZlf.class);
        verify(accountMapper).updateById(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(CommonConstants.ACCOUNT_STATUS_WAIT_AUDIT);
        assertThat(captor.getValue().getAuditStatus()).isEqualTo(CommonConstants.AUDIT_WAIT);
    }

    /* ============================== 审核 / 上下架 ============================== */

    @Test
    @DisplayName("审核通过：WAIT_AUDIT -> ON_SALE 且 auditStatus=PASS")
    void audit_pass_shouldTurnOnSale() {
        loginAs(1L, "admin", "ADMIN");
        when(accountMapper.selectById(1L)).thenReturn(
                account(1L, SELLER_ID, CommonConstants.ACCOUNT_STATUS_WAIT_AUDIT));
        when(accountMapper.audit(eq(1L), anyString(), anyString(), anyString())).thenReturn(1);
        AccountAuditDTO dto = new AccountAuditDTO();
        dto.setPass(true);
        dto.setAuditRemark("资料齐全，审核通过");

        accountService.audit(1L, dto);

        verify(accountMapper).audit(1L, CommonConstants.ACCOUNT_STATUS_ON_SALE,
                CommonConstants.AUDIT_PASS, "资料齐全，审核通过");
    }

    @Test
    @DisplayName("下架规则：仅 ON_SALE 可下架，其他状态返回 2002（ACCOUNT_STATUS_ILLEGAL）")
    void offline_onlyOnSaleAllowed() {
        when(accountMapper.selectById(1L)).thenReturn(
                account(1L, SELLER_ID, CommonConstants.ACCOUNT_STATUS_ON_SALE));
        when(accountMapper.offline(1L)).thenReturn(1);

        accountService.offline(1L);
        verify(accountMapper).offline(1L);

        when(accountMapper.selectById(2L)).thenReturn(
                account(2L, SELLER_ID, CommonConstants.ACCOUNT_STATUS_WAIT_AUDIT));
        BusinessException ex = catchThrowableOfType(() -> accountService.offline(2L), BusinessException.class);
        assertThat(ex).isNotNull();
        assertThat(ex.getCode()).isEqualTo(ResultCode.ACCOUNT_STATUS_ILLEGAL.getCode());
        verify(accountMapper, never()).offline(2L);
    }

    @Test
    @DisplayName("上架规则：仅已下架且审核通过可重新上架，驳回商品返回 2002")
    void online_requiresOfflineAndAuditPassed() {
        GameAccountZlf rejected = account(1L, SELLER_ID, CommonConstants.ACCOUNT_STATUS_OFFLINE);
        rejected.setAuditStatus(CommonConstants.AUDIT_REJECT);
        when(accountMapper.selectById(1L)).thenReturn(rejected);

        BusinessException ex = catchThrowableOfType(() -> accountService.online(1L), BusinessException.class);
        assertThat(ex).isNotNull();
        assertThat(ex.getCode()).isEqualTo(ResultCode.ACCOUNT_STATUS_ILLEGAL.getCode());
        verify(accountMapper, never()).online(1L);

        GameAccountZlf passed = account(2L, SELLER_ID, CommonConstants.ACCOUNT_STATUS_OFFLINE);
        passed.setAuditStatus(CommonConstants.AUDIT_PASS);
        when(accountMapper.selectById(2L)).thenReturn(passed);
        when(accountMapper.online(2L)).thenReturn(1);

        accountService.online(2L);
        verify(accountMapper).online(2L);
    }

    /* ============================== 内部接口 ============================== */

    @Test
    @DisplayName("锁定成功：条件更新命中（ON_SALE -> LOCKED）返回 true")
    void lock_shouldSucceedWhenConditionUpdateHit() {
        when(accountMapper.lock(1L, ORDER_NO)).thenReturn(1);

        boolean success = accountService.lock(1L, ORDER_NO);

        assertThat(success).isTrue();
        verify(accountMapper).lock(1L, ORDER_NO);
    }

    @Test
    @DisplayName("锁定失败：商品已被锁定/售出时条件更新返回 0，返回 false 且不抛异常")
    void lock_shouldFailWhenConditionUpdateMiss() {
        when(accountMapper.lock(1L, ORDER_NO)).thenReturn(0);

        boolean success = accountService.lock(1L, ORDER_NO);

        assertThat(success).isFalse();
        verify(accountMapper).lock(1L, ORDER_NO);
    }

    @Test
    @DisplayName("解锁：只释放属于该订单的锁定，其他订单号解锁失败")
    void unlock_shouldOnlyReleaseMatchedOrder() {
        when(accountMapper.unlock(1L, ORDER_NO)).thenReturn(1);
        when(accountMapper.unlock(1L, "ZG-OTHER-ORDER")).thenReturn(0);

        assertThat(accountService.unlock(1L, ORDER_NO)).isTrue();
        assertThat(accountService.unlock(1L, "ZG-OTHER-ORDER")).isFalse();
        verify(accountMapper).unlock(1L, ORDER_NO);
        verify(accountMapper).unlock(1L, "ZG-OTHER-ORDER");
    }

    @Test
    @DisplayName("评分同步：调用 updateRating 更新平均分")
    void rating_shouldUpdateAverage() {
        when(accountMapper.selectById(1L)).thenReturn(
                account(1L, SELLER_ID, CommonConstants.ACCOUNT_STATUS_SOLD));
        AccountRatingDTO dto = new AccountRatingDTO(new BigDecimal("4.50"), ORDER_NO);

        accountService.rating(1L, dto);

        verify(accountMapper).updateRating(1L, new BigDecimal("4.50"));
    }

    /* ============================== 详情 ============================== */

    @Test
    @DisplayName("详情：浏览量 +1，已登录用户返回收藏状态与图片列表")
    void detail_shouldIncrementViewCountAndFillFavorite() {
        AccountDetailVO detail = new AccountDetailVO();
        detail.setId(1L);
        detail.setViewCount(326);
        detail.setImagesJson("[\"https://img.zlf-game.com/account/king-0001-1.jpg\"]");
        when(accountMapper.selectDetailById(1L)).thenReturn(detail);
        when(accountImageMapper.selectUrlsByAccountId(1L))
                .thenReturn(List.of("https://img.zlf-game.com/account/king-0001-1.jpg"));
        when(favoriteMapper.selectByUserAndAccount(SELLER_ID, 1L)).thenReturn(new AccountFavoriteZlf());

        AccountDetailVO result = accountService.detail(1L);

        assertThat(result.getViewCount()).isEqualTo(327);
        assertThat(result.getImages()).containsExactly("https://img.zlf-game.com/account/king-0001-1.jpg");
        assertThat(result.getCoverImage()).isEqualTo("https://img.zlf-game.com/account/king-0001-1.jpg");
        assertThat(result.getFavorited()).isTrue();
        verify(accountMapper).incrementViewCount(1L);
    }

    /* ============================== 测试辅助方法 ============================== */

    private void loginAs(Long userId, String username, String role) {
        UserContext.set(new LoginUser(userId, username, "昵称" + userId, role, "test-token"));
    }

    private UserValidateVO validSeller(String nickname) {
        UserValidateVO user = new UserValidateVO();
        user.setUserId(SELLER_ID);
        user.setUsername("seller01");
        user.setNickname(nickname);
        user.setRole(CommonConstants.ROLE_USER);
        user.setStatus(CommonConstants.USER_STATUS_ENABLED);
        user.setCreditScore(100);
        user.setValid(true);
        return user;
    }

    private GameInfoZlf game(Long id, Long categoryId, int status) {
        GameInfoZlf game = new GameInfoZlf();
        game.setId(id);
        game.setCategoryId(categoryId);
        game.setName("王者荣耀");
        game.setStatus(status);
        game.setHotScore(98);
        return game;
    }

    private GameAccountZlf account(Long id, Long sellerId, String status) {
        GameAccountZlf account = new GameAccountZlf();
        account.setId(id);
        account.setListingNo("ZL20260104100100000001");
        account.setSellerId(sellerId);
        account.setGameId(1L);
        account.setCategoryId(1L);
        account.setTitle("王者荣耀 V10 全英雄 208 皮肤 荣耀王者段位");
        account.setTradeType(CommonConstants.TRADE_TYPE_BOTH);
        account.setSalePrice(new BigDecimal("2688.00"));
        account.setRentPrice(new BigDecimal("58.00"));
        account.setDeposit(new BigDecimal("300.00"));
        account.setStatus(status);
        account.setAuditStatus(CommonConstants.AUDIT_PASS);
        account.setCreateTime(LocalDateTime.of(2026, 1, 4, 10, 1));
        return account;
    }

    private AccountCreateDTO createDTO() {
        AccountCreateDTO dto = new AccountCreateDTO();
        dto.setGameId(1L);
        dto.setServerName("安卓 QQ 区 201 区");
        dto.setPlatform("安卓");
        dto.setTitle("王者荣耀 V10 全英雄 208 皮肤 荣耀王者段位");
        dto.setDescription("账号等级 30 级，全英雄 120 个，208 皮肤。");
        dto.setAccountLevel(30);
        dto.setRankTitle("荣耀王者 50 星");
        dto.setHeroCount(120);
        dto.setSkinCount(208);
        dto.setSalePrice(new BigDecimal("2688.00"));
        dto.setRentPrice(new BigDecimal("58.00"));
        dto.setDeposit(new BigDecimal("300.00"));
        dto.setTradeType(CommonConstants.TRADE_TYPE_BOTH);
        dto.setExternalLink("https://www.5173.com/item/ZL-game-king-0001");
        dto.setContactType("WECHAT");
        dto.setContactValue("zlf_seller_01");
        dto.setImages(List.of("https://img.zlf-game.com/account/king-0001-1.jpg",
                "https://img.zlf-game.com/account/king-0001-2.jpg"));
        dto.setTags("V10,全英雄,限定皮肤");
        return dto;
    }

    private AccountUpdateDTO updateDTO() {
        AccountUpdateDTO dto = new AccountUpdateDTO();
        dto.setTitle("王者荣耀 V10 全英雄 208 皮肤（已降价）");
        dto.setTradeType(CommonConstants.TRADE_TYPE_BOTH);
        dto.setSalePrice(new BigDecimal("2488.00"));
        dto.setRentPrice(new BigDecimal("52.00"));
        dto.setDeposit(new BigDecimal("300.00"));
        dto.setExternalLink("https://www.5173.com/item/ZL-game-king-0001");
        return dto;
    }
}
