/* 账号档案：详情、收藏、举报、下单 */

import { api, session } from '../api.js';
import {
  bindPlateImages, confirmDialog, contactTypeText, escapeHtml, fmtDate, fmtMoney,
  icon, navigate, openModal, plate, ratingText, safeUrl, setLoading, stamps, toast,
  tradeTypeText,
} from '../ui.js';
import { mountDotLoader } from '../leibox.js';

const REPORT_TYPES = ['虚假信息', '价格欺诈', '违规账号', '其他'];

function priceBlock(account) {
  const sale = Number(account.salePrice) > 0 ? Number(account.salePrice) : 0;
  const rent = Number(account.rentPrice) > 0 ? Number(account.rentPrice) : 0;
  const deposit = Number(account.deposit) > 0 ? Number(account.deposit) : 0;
  const parts = [];
  if (sale) {
    parts.push(`<div class="price-item"><div class="label">出售价</div><div class="value">¥${fmtMoney(sale)}</div></div>`);
  }
  if (rent) {
    parts.push(`<div class="price-item"><div class="label">日租价</div><div class="value">¥${fmtMoney(rent)}<small>/ 天</small></div>${deposit ? `<div class="sub">押金 ¥${fmtMoney(deposit)}</div>` : ''}</div>`);
  }
  if (!parts.length) parts.push('<div class="price-item"><div class="label">价格</div><div class="value">面议</div></div>');
  return `<div class="price-panel">${parts.join('')}</div>`;
}

function specRow(label, value, mono = false) {
  const text = value === undefined || value === null || value === '' ? '未填写' : value;
  return `<div class="row"><dt>${escapeHtml(label)}</dt><dd class="${mono ? 'num' : ''}">${escapeHtml(String(text))}</dd></div>`;
}

export async function renderAccount({ root, params }) {
  const id = Number(params[0]);
  root.innerHTML = '<div class="wrap"><div class="route-loading"><div class="loader-panel" id="account-loader"></div><p class="route-loading-text">LOADING / 正在读取账号档案</p></div></div>';
  const loader = mountDotLoader(root.querySelector('#account-loader'), '正在读取账号档案');
  setLoading(true);
  let account;
  try {
    account = await api.account(id);
  } catch (err) {
    root.innerHTML = `<div class="wrap"><div class="page-head"><h1>账号档案不存在</h1></div>
      <div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>
      <a class="btn btn-secondary" href="#/market">回到市场</a></div>`;
    setLoading(false);
    return;
  } finally {
    setLoading(false);
    try { loader.destroy(); } catch (e) { /* ignore */ }
  }

  let seller = null;
  if (account.sellerId) {
    try {
      seller = await api.publicUser(account.sellerId);
    } catch (err) {
      seller = null;
    }
  }

  const images = Array.isArray(account.images) ? account.images.map(safeUrl).filter(Boolean) : [];
  let activeImage = images[0] || safeUrl(account.coverImage) || '';
  const isOwner = session.loggedIn && session.user && Number(session.user.id) === Number(account.sellerId);
  const canBuy = session.loggedIn && !isOwner && account.status === 'ON_SALE';
  const canFavorite = session.loggedIn && !isOwner;
  const trade = account.tradeType || 'SALE';
  const external = safeUrl(account.externalLink);

  root.innerHTML = `<div class="wrap">
    <nav class="crumbs" aria-label="位置">
      <a href="#/market">市场</a><span class="sep">/</span>
      <span>${escapeHtml(account.gameName || '账号')}</span><span class="sep">/</span>
      <span>档案 ${escapeHtml(account.listingNo || String(account.id))}</span>
    </nav>

    <div class="account-page">
      <div class="gallery">
        <div class="gallery-main" id="gallery-main">${plate(account, { image: activeImage, full: true })}</div>
        ${images.length > 1 ? `<div class="gallery-thumbs" role="group" aria-label="账号图片">
          ${images.map((url, index) => `<button type="button" class="thumb" data-img="${escapeHtml(url)}" aria-current="${index === 0}" aria-label="查看第 ${index + 1} 张图片"><img src="${escapeHtml(url)}" alt="" loading="lazy" data-plate-image></button>`).join('')}
        </div>` : ''}
      </div>

      <div class="account-info">
        <p class="eyebrow"><span>ARCHIVE</span> 账号档案 / ${escapeHtml(account.listingNo || String(account.id))}</p>
        <div class="account-meta">
          ${stamps.account(account.status)}
          ${stamps.audit(account.auditStatus)}
          <span>${escapeHtml(account.gameName || '未标注游戏')}</span>
          <span class="dot">·</span>
          <span>${escapeHtml(account.categoryName || '未分类')}</span>
          <span class="dot">·</span>
          <span>${escapeHtml(account.serverName || '未填大区')}</span>
          <span class="dot">·</span>
          <span>${escapeHtml(account.platform || '未填平台')}</span>
        </div>
        <h1 class="account-title">${escapeHtml(account.title)}</h1>
        <p class="muted small">挂牌编号 <span class="mono">${escapeHtml(account.listingNo || String(account.id))}</span> · 发布 ${fmtDate(account.createTime)} · 浏览 ${Number(account.viewCount) || 0} · 收藏 <span id="fav-count">${Number(account.favoriteCount) || 0}</span></p>

        ${priceBlock(account)}

        <dl class="spec-dl">
          ${specRow('交易方式', tradeTypeText(account.tradeType))}
          ${specRow('账号等级', account.accountLevel ? `Lv.${account.accountLevel}` : '', true)}
          ${specRow('段位 / 战力', account.rankTitle)}
          ${specRow('英雄 / 角色数', account.heroCount, true)}
          ${specRow('皮肤数', account.skinCount, true)}
          ${specRow('账号评分', ratingText(account.rating), true)}
          ${specRow('联系方式', account.contactValue ? `${contactTypeText(account.contactType)} ${account.contactValue}` : '')}
        </dl>

        ${account.auditRemark && (isOwner || session.admin) ? `<div class="notice" style="margin-top:16px">审核意见：${escapeHtml(account.auditRemark)}</div>` : ''}

        <div class="detail-actions">
          ${canBuy && (trade === 'SALE' || trade === 'BOTH') ? `<button type="button" class="btn" data-order="SALE">购买账号 · ¥${fmtMoney(account.salePrice)}</button>` : ''}
          ${canBuy && (trade === 'RENT' || trade === 'BOTH') ? `<button type="button" class="btn ${trade === 'BOTH' ? 'btn-secondary' : ''}" data-order="RENT">租用账号 · ¥${fmtMoney(account.rentPrice)} / 天</button>` : ''}
          ${isOwner ? '<button type="button" class="btn" data-owner="edit">编辑挂牌</button>' : ''}
          ${isOwner && account.status === 'ON_SALE' ? '<button type="button" class="btn btn-secondary" data-owner="offline">下架</button>' : ''}
          ${isOwner && account.status === 'OFFLINE' ? '<button type="button" class="btn btn-secondary" data-owner="online">重新上架</button>' : ''}
          ${isOwner && (account.status === 'WAIT_AUDIT' || account.status === 'OFFLINE') ? '<button type="button" class="btn btn-danger" data-owner="delete">删除</button>' : ''}
          ${canFavorite ? `<button type="button" class="btn btn-secondary" data-favorite aria-pressed="${account.favorited ? 'true' : 'false'}">${icon('heart', 15)} ${account.favorited ? '已收藏' : '收藏'}</button>` : ''}
          ${session.loggedIn && !isOwner ? `<button type="button" class="btn btn-secondary" data-report>${icon('flag', 15)} 举报</button>` : ''}
        </div>

        ${!session.loggedIn ? `<p class="detail-note">登录后才能下单、收藏或举报。<a class="link" href="#/login?next=${encodeURIComponent(`/account/${account.id}`)}">去登录</a></p>` : ''}
        ${isOwner ? '<p class="detail-note">这是你自己发布的账号，不能对自己下单。</p>' : ''}
        ${account.status === 'LOCKED' ? '<p class="detail-note">该账号正被其他订单锁定，暂时不能下单。</p>' : ''}
        ${account.status === 'SOLD' ? '<p class="detail-note">该账号已售出，仅作为记录展示。</p>' : ''}

        <div class="seller-box">
          <div class="seller-head">
            <div>
              <div class="seller-name">${escapeHtml(account.sellerName || seller?.nickname || '卖家信息读取中')}</div>
              <div class="seller-facts">
                ${seller ? `信用分 <span class="mono">${Number(seller.creditScore) || 0}</span> · 角色 ${escapeHtml(seller.statusText || '')} · 加入于 ${fmtDate(seller.createTime, false)}` : '卖家公开信息暂不可用'}
              </div>
            </div>
            <span class="small muted">卖家编号 <span class="mono">${escapeHtml(String(account.sellerId || ''))}</span></span>
          </div>
          <div class="seller-facts" style="margin-top:10px">
            联系卖家时请说明来自账号图录。交易在平台内完成即可，金额不由买卖双方在聊天中结算。
          </div>
        </div>

        ${external ? `<p class="small" style="margin-top:14px">卖家提供的外部展示链接：<a class="external-link" href="${escapeHtml(external)}" target="_blank" rel="noopener noreferrer nofollow">${escapeHtml(external)}${icon('external')}</a><br><span class="muted">外部链接由卖家提供，平台不托管账号，请自行判断。</span></p>` : ''}

        ${account.description ? `<div class="description-block">
          <h2 class="block-title" style="font-size:18px">卖家描述</h2>
          <p>${escapeHtml(account.description)}</p>
          ${account.tags ? `<div style="margin-top:12px">${String(account.tags).split(',').filter(Boolean).map((tag) => `<span class="tag">${escapeHtml(tag)}</span>`).join('')}</div>` : ''}
        </div>` : ''}
      </div>
    </div>
  </div>`;

  bindPlateImages(root);

  root.querySelectorAll('[data-img]').forEach((button) => {
    button.addEventListener('click', () => {
      activeImage = button.dataset.img;
      root.querySelector('#gallery-main').innerHTML = plate(account, { image: activeImage, full: true });
      bindPlateImages(root);
      root.querySelectorAll('[data-img]').forEach((item) => item.setAttribute('aria-current', String(item === button)));
    });
  });

  function requireLogin(nextPath) {
    if (session.loggedIn) return true;
    navigate(`#/login?next=${encodeURIComponent(nextPath)}`);
    return false;
  }

  root.querySelectorAll('[data-order]').forEach((button) => {
    button.addEventListener('click', () => {
      if (!requireLogin(`/account/${account.id}`)) return;
      openOrderModal(account, button.dataset.order);
    });
  });

  const favoriteButton = root.querySelector('[data-favorite]');
  if (favoriteButton) {
    favoriteButton.addEventListener('click', async () => {
      if (!requireLogin(`/account/${account.id}`)) return;
      const active = favoriteButton.getAttribute('aria-pressed') === 'true';
      favoriteButton.disabled = true;
      try {
        const count = active ? await api.unfavorite(account.id) : await api.favorite(account.id);
        favoriteButton.setAttribute('aria-pressed', String(!active));
        favoriteButton.innerHTML = `${icon('heart', 15)} ${active ? '收藏' : '已收藏'}`;
        const counter = root.querySelector('#fav-count');
        if (counter && Number.isFinite(Number(count))) counter.textContent = String(count);
        toast(active ? '已取消收藏' : '已加入收藏', 'ok');
      } catch (err) {
        toast(err.message || '操作失败', 'err');
      } finally {
        favoriteButton.disabled = false;
      }
    });
  }

  const reportButton = root.querySelector('[data-report]');
  if (reportButton) {
    reportButton.addEventListener('click', () => {
      if (!requireLogin(`/account/${account.id}`)) return;
      openReportModal(account);
    });
  }

  root.querySelectorAll('[data-owner]').forEach((button) => {
    button.addEventListener('click', async () => {
      const action = button.dataset.owner;
      if (action === 'edit') {
        navigate(`#/publish/${account.id}`);
        return;
      }
      if (action === 'offline') {
        if (!await confirmDialog({ title: '下架账号', message: '下架后账号不再出现在市场，可再重新上架。', okText: '确认下架' })) return;
        setLoading(true);
        try {
          await api.offlineAccount(account.id);
          toast('账号已下架', 'ok');
          renderAccount({ root, params });
        } catch (err) {
          toast(err.message || '下架失败', 'err');
        } finally {
          setLoading(false);
        }
        return;
      }
      if (action === 'online') {
        setLoading(true);
        try {
          await api.onlineAccount(account.id);
          toast('账号已重新上架', 'ok');
          renderAccount({ root, params });
        } catch (err) {
          toast(err.message || '上架失败', 'err');
        } finally {
          setLoading(false);
        }
        return;
      }
      if (action === 'delete') {
        if (!await confirmDialog({ title: '删除挂牌', message: '删除后该挂牌不再显示，操作不可撤销。', okText: '确认删除', danger: true })) return;
        setLoading(true);
        try {
          await api.deleteAccount(account.id);
          toast('挂牌已删除', 'ok');
          navigate('#/me');
        } catch (err) {
          toast(err.message || '删除失败', 'err');
        } finally {
          setLoading(false);
        }
      }
    });
  });
}

function openOrderModal(account, tradeType) {
  const trade = account.tradeType || 'SALE';
  const allowRent = trade === 'RENT' || trade === 'BOTH';
  const allowSale = trade === 'SALE' || trade === 'BOTH';
  const salePrice = Number(account.salePrice) || 0;
  const rentPrice = Number(account.rentPrice) || 0;
  const deposit = Number(account.deposit) || 0;

  const body = `<form id="order-form" novalidate>
    <div class="field">
      <span class="field-label">交易方式</span>
      <div class="check-row"><label><input type="radio" name="tradeType" value="SALE" ${tradeType === 'SALE' || !allowRent ? 'checked' : ''}> 购买，价格 ¥${fmtMoney(salePrice)}</label></div>
      ${allowRent ? `<div class="check-row"><label><input type="radio" name="tradeType" value="RENT" ${tradeType === 'RENT' ? 'checked' : ''}> 租用，¥${fmtMoney(rentPrice)} / 天，押金 ¥${fmtMoney(deposit)}</label></div>` : ''}
    </div>
    <div class="field" id="rent-days-field" hidden>
      <label for="rent-days">租用天数</label>
      <input class="input" id="rent-days" name="rentDays" type="number" min="1" max="365" value="3" inputmode="numeric">
      <div class="hint">1 至 365 天，金额为 日租价 × 天数 + 押金。</div>
    </div>
    <div class="notice notice-accent" id="amount-preview"></div>
    <p class="small muted">提交后账号会被锁定，金额以服务端计算为准。未支付前可以取消订单，账号回到在售。</p>
    <div class="field-error" data-error="order"></div>
  </form>`;

  const modal = openModal({
    title: '下单确认',
    body,
    footer: `<button type="button" class="btn btn-secondary" data-close>取消</button>
             <button type="button" class="btn" data-submit>提交订单</button>`,
    onMount(dialog) {
      const form = dialog.querySelector('#order-form');
      const rentField = dialog.querySelector('#rent-days-field');
      const preview = dialog.querySelector('#amount-preview');
      const rentInput = dialog.querySelector('#rent-days');

      function currentType() {
        const checked = form.querySelector('input[name="tradeType"]:checked');
        return checked ? checked.value : 'SALE';
      }
      function update() {
        const type = currentType();
        rentField.hidden = type !== 'RENT';
        if (type === 'RENT') {
          const days = Math.min(365, Math.max(1, Number(rentInput.value) || 1));
          preview.textContent = `预计金额 ¥${fmtMoney(rentPrice * days + deposit)}（${days} 天 × ¥${fmtMoney(rentPrice)} + 押金 ¥${fmtMoney(deposit)}）`;
        } else {
          preview.textContent = `预计金额 ¥${fmtMoney(salePrice)}（购买）`;
        }
      }
      form.addEventListener('change', update);
      rentInput.addEventListener('input', update);
      update();

      dialog.querySelector('[data-close]').addEventListener('click', () => modal.close());
      dialog.querySelector('[data-submit]').addEventListener('click', async () => {
        const type = currentType();
        const payload = { accountId: account.id, tradeType: type };
        if (type === 'RENT') {
          const days = Number(rentInput.value);
          if (!Number.isInteger(days) || days < 1 || days > 365) {
            dialog.querySelector('[data-error="order"]').textContent = '租用天数需为 1 至 365 的整数';
            return;
          }
          payload.rentDays = days;
        }
        const submit = dialog.querySelector('[data-submit]');
        submit.disabled = true;
        setLoading(true);
        try {
          const order = await api.createOrder(payload);
          modal.close();
          toast('订单已创建，账号已锁定', 'ok');
          navigate(`#/orders/${order.id}`);
        } catch (err) {
          dialog.querySelector('[data-error="order"]').textContent = err.message || '下单失败';
        } finally {
          setLoading(false);
          submit.disabled = false;
        }
      });
    },
  });
  return modal;
}

function openReportModal(account) {
  const body = `<form id="report-form" novalidate>
    <div class="field">
      <label for="report-type">举报类型</label>
      <select class="select" id="report-type" name="reportType">
        ${REPORT_TYPES.map((item) => `<option value="${item}">${item}</option>`).join('')}
      </select>
    </div>
    <div class="field">
      <label for="report-content">说明</label>
      <textarea class="textarea" id="report-content" name="content" maxlength="500" placeholder="描述你看到的问题，例如描述与截图不符。"></textarea>
    </div>
    <div class="field-error" data-error="report"></div>
  </form>`;
  const modal = openModal({
    title: '举报账号',
    body,
    footer: '<button type="button" class="btn btn-secondary" data-close>取消</button><button type="button" class="btn" data-submit>提交举报</button>',
    onMount(dialog) {
      dialog.querySelector('[data-close]').addEventListener('click', () => modal.close());
      dialog.querySelector('[data-submit]').addEventListener('click', async () => {
        const reportType = dialog.querySelector('#report-type').value;
        const content = dialog.querySelector('#report-content').value.trim();
        if (content.length > 500) {
          dialog.querySelector('[data-error="report"]').textContent = '说明不能超过 500 字';
          return;
        }
        const submit = dialog.querySelector('[data-submit]');
        submit.disabled = true;
        setLoading(true);
        try {
          await api.reportAccount(account.id, { reportType, content });
          modal.close();
          toast('举报已提交，管理员会处理', 'ok');
        } catch (err) {
          dialog.querySelector('[data-error="report"]').textContent = err.message || '提交失败';
        } finally {
          setLoading(false);
          submit.disabled = false;
        }
      });
    },
  });
  return modal;
}
