/* 我的：挂牌、订单、收藏、通知、资料 */

import { api, session } from '../api.js';
import {
  bindPlateImages, confirmDialog, emptyState, escapeHtml, fmtDate, fmtMoney, fmtInt,
  icon, navigate, notificationTypeText, pagination, plate, roleText, setLoading, stamps,
  toast, tradeTypeText,
} from '../ui.js';

const state = {
  tab: 'listings',
  listingStatus: '',
  orderRole: 'BUYER',
  orderStatus: '',
  notifFilter: '',
};

const TABS = [
  ['listings', '我的挂牌'],
  ['orders', '订单'],
  ['favorites', '收藏'],
  ['notices', '站内通知'],
  ['profile', '资料'],
];

function tabBar() {
  return `<div class="tabs" role="tablist" aria-label="我的">
    ${TABS.map(([key, label]) => `<button type="button" class="tab" role="tab" data-tab="${key}" aria-selected="${state.tab === key}">${label}<span class="badge" data-badge="${key}"></span></button>`).join('')}
  </div>`;
}

function listingRow(account) {
  const canEdit = account.status === 'WAIT_AUDIT' || account.status === 'OFFLINE';
  const canDelete = canEdit;
  return `<tr>
    <td data-label="账号"><div class="cell-title"><a href="#/account/${account.id}">${escapeHtml(account.title)}</a></div>
      <p class="muted small">${escapeHtml(account.gameName || '')} · ${escapeHtml(account.serverName || '未填大区')} · ${escapeHtml(tradeTypeText(account.tradeType))}</p></td>
    <td data-label="状态">${stamps.account(account.status)} ${account.auditStatus === 'REJECT' ? stamps.audit('REJECT') : ''}</td>
    <td data-label="价格" class="num">${Number(account.salePrice) > 0 ? `¥${fmtMoney(account.salePrice)}` : Number(account.rentPrice) > 0 ? `¥${fmtMoney(account.rentPrice)} / 天` : '面议'}</td>
    <td data-label="数据" class="small muted">浏览 ${Number(account.viewCount) || 0} · 收藏 ${Number(account.favoriteCount) || 0}</td>
    <td data-label="操作" class="actions">
      <a class="btn-ghost btn-sm" href="#/account/${account.id}">查看</a>
      ${canEdit ? `<a class="btn-ghost btn-sm" href="#/publish/${account.id}">编辑</a>` : ''}
      ${account.status === 'ON_SALE' ? `<button type="button" class="btn-ghost btn-sm" data-offline="${account.id}">下架</button>` : ''}
      ${account.status === 'OFFLINE' ? `<button type="button" class="btn-ghost btn-sm" data-online="${account.id}">上架</button>` : ''}
      ${canDelete ? `<button type="button" class="btn-ghost btn-sm" data-delete="${account.id}">删除</button>` : ''}
    </td>
  </tr>`;
}

function orderRow(order) {
  return `<tr>
    <td data-label="订单"><div class="cell-title"><a href="#/orders/${order.id}" class="mono">${escapeHtml(order.orderNo)}</a></div>
      <p class="muted small">${escapeHtml(order.accountTitle)}</p></td>
    <td data-label="金额" class="num">¥${fmtMoney(order.amount)}</td>
    <td data-label="状态">${stamps.order(order.status)}</td>
    <td data-label="时间" class="small muted">${fmtDate(order.createTime)}</td>
    <td data-label="操作" class="actions"><a class="btn-ghost btn-sm" href="#/orders/${order.id}">查看</a></td>
  </tr>`;
}

export async function renderMe({ root, query }) {
  if (!session.loggedIn) {
    navigate('#/login?next=%2Fme');
    return;
  }
  const queryTab = query && query.get ? query.get('tab') : '';
  state.tab = TABS.some(([key]) => key === queryTab) ? queryTab : 'listings';
  const user = session.user;

  root.innerHTML = `<div class="wrap">
    <div class="me-head">
      <div>
        <p class="eyebrow"><span>04</span> ACCOUNT / 我的</p>
        <h1>我的</h1>
        <p class="muted small" style="margin-top:4px">${escapeHtml(user.username)} · ${escapeHtml(roleText(user.role))}</p>
      </div>
      <div class="me-facts">
        <div><b>${fmtInt(user.creditScore)}</b>信用分</div>
        <div><b>${escapeHtml(user.statusText || (Number(user.status) === 1 ? '启用' : '禁用'))}</b>账号状态</div>
        <div><b>${fmtDate(user.createTime, false)}</b>注册时间</div>
      </div>
    </div>
    ${tabBar()}
    <div id="me-body" aria-live="polite"></div>
  </div>`;

  root.querySelectorAll('[data-tab]').forEach((button) => {
      button.addEventListener('click', () => {
        state.tab = button.dataset.tab;
        root.querySelectorAll('[data-tab]').forEach((item) => item.setAttribute('aria-selected', String(item === button)));
        try { history.replaceState(null, '', `#/me?tab=${state.tab}`); } catch (err) { /* ignore */ }
        renderBody();
      });
  });

  const body = root.querySelector('#me-body');

  function bindPager(container, page, onChange) {
    container.querySelectorAll('[data-page]').forEach((button) => {
      button.addEventListener('click', () => onChange(Number(button.dataset.page)));
    });
  }

  async function renderListings() {
    body.innerHTML = `<div class="list-filter">
      <label class="muted" for="listing-status">状态</label>
      <select class="select" id="listing-status">
        <option value="">全部</option>
        ${[['WAIT_AUDIT', '待审核'], ['ON_SALE', '在售'], ['LOCKED', '已锁定'], ['SOLD', '已售出'], ['OFFLINE', '已下架']].map(([value, label]) => `<option value="${value}" ${state.listingStatus === value ? 'selected' : ''}>${label}</option>`).join('')}
      </select>
      <a class="btn btn-secondary btn-sm" href="#/publish">挂牌新账号</a>
    </div><div id="listing-box"><div class="notice">读取中</div></div>`;
    body.querySelector('#listing-status').addEventListener('change', (event) => {
      state.listingStatus = event.target.value;
      renderListings();
    });
    try {
      const page = await api.mine({ pageNum: 1, pageSize: 50, status: state.listingStatus });
      const box = body.querySelector('#listing-box');
      if (!page || !page.list || !page.list.length) {
        box.innerHTML = emptyState('还没有挂牌', '发布一条账号，审核通过后会出现在市场。', '<div style="margin-top:14px"><a class="btn btn-sm" href="#/publish">挂牌账号</a></div>');
        return;
      }
      box.innerHTML = `<div class="table-wrap"><table class="data-table">
        <thead><tr><th>账号</th><th>状态</th><th>价格</th><th>数据</th><th>操作</th></tr></thead>
        <tbody>${page.list.map(listingRow).join('')}</tbody>
      </table></div>`;
      box.querySelectorAll('[data-offline]').forEach((button) => button.addEventListener('click', () => ownerAction('offline', Number(button.dataset.offline))));
      box.querySelectorAll('[data-online]').forEach((button) => button.addEventListener('click', () => ownerAction('online', Number(button.dataset.online))));
      box.querySelectorAll('[data-delete]').forEach((button) => button.addEventListener('click', () => ownerAction('delete', Number(button.dataset.delete))));
    } catch (err) {
      body.querySelector('#listing-box').innerHTML = `<div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>`;
    }
  }

  async function ownerAction(action, id) {
    if (action === 'offline') {
      if (!await confirmDialog({ title: '下架账号', message: '下架后账号不再出现在市场，可再重新上架。', okText: '确认下架' })) return;
      try { await api.offlineAccount(id); toast('已下架', 'ok'); renderListings(); } catch (err) { toast(err.message || '操作失败', 'err'); }
      return;
    }
    if (action === 'online') {
      try { await api.onlineAccount(id); toast('已重新上架', 'ok'); renderListings(); } catch (err) { toast(err.message || '操作失败', 'err'); }
      return;
    }
    if (action === 'delete') {
      if (!await confirmDialog({ title: '删除挂牌', message: '删除后不可恢复。', okText: '确认删除', danger: true })) return;
      try { await api.deleteAccount(id); toast('已删除', 'ok'); renderListings(); } catch (err) { toast(err.message || '删除失败', 'err'); }
    }
  }

  async function renderOrders() {
    body.innerHTML = `<div class="list-filter">
      <select class="select" id="order-role" aria-label="订单角色">
        <option value="BUYER" ${state.orderRole === 'BUYER' ? 'selected' : ''}>我买到的</option>
        <option value="SELLER" ${state.orderRole === 'SELLER' ? 'selected' : ''}>我卖出的</option>
      </select>
      <select class="select" id="order-status" aria-label="订单状态">
        <option value="">全部状态</option>
        ${[['PENDING_PAYMENT', '待付款'], ['PAID', '已付款待交易'], ['COMPLETED', '已完成'], ['CANCELLED', '已取消']].map(([value, label]) => `<option value="${value}" ${state.orderStatus === value ? 'selected' : ''}>${label}</option>`).join('')}
      </select>
    </div><div id="order-box"><div class="notice">读取中</div></div>`;
    body.querySelector('#order-role').addEventListener('change', (event) => {
      state.orderRole = event.target.value;
      renderOrders();
    });
    body.querySelector('#order-status').addEventListener('change', (event) => {
      state.orderStatus = event.target.value;
      renderOrders();
    });
    try {
      const page = await api.orders({ pageNum: 1, pageSize: 50, role: state.orderRole, status: state.orderStatus });
      const box = body.querySelector('#order-box');
      if (!page || !page.list || !page.list.length) {
        box.innerHTML = emptyState('没有订单', state.orderRole === 'BUYER' ? '在市场里挑一条账号下单，订单会出现在这里。' : '你卖出的订单会出现在这里。', '<div style="margin-top:14px"><a class="btn btn-sm" href="#/market">去市场</a></div>');
        return;
      }
      box.innerHTML = `<div class="table-wrap"><table class="data-table">
        <thead><tr><th>订单</th><th>金额</th><th>状态</th><th>时间</th><th>操作</th></tr></thead>
        <tbody>${page.list.map(orderRow).join('')}</tbody>
      </table></div>`;
    } catch (err) {
      body.querySelector('#order-box').innerHTML = `<div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>`;
    }
  }

  async function renderFavorites() {
    body.innerHTML = '<div id="fav-box"><div class="notice">读取中</div></div>';
    try {
      const page = await api.favorites({ pageNum: 1, pageSize: 50 });
      const box = body.querySelector('#fav-box');
      if (!page || !page.list || !page.list.length) {
        box.innerHTML = emptyState('还没有收藏', '在账号档案里点收藏，方便回来看。', '<div style="margin-top:14px"><a class="btn btn-sm" href="#/market">去市场</a></div>');
        return;
      }
      box.innerHTML = page.list.map((account) => `<article class="account-row">
        <a href="#/account/${account.id}" class="plate-link">${plate(account)}</a>
        <div class="row-main"><a class="row-title" href="#/account/${account.id}">${escapeHtml(account.title)}</a>
          <p class="row-meta">${escapeHtml(account.gameName || '')} · ${escapeHtml(account.serverName || '')} · ${escapeHtml(tradeTypeText(account.tradeType))}</p></div>
        <div class="row-spec"><span>${escapeHtml(account.rankTitle || '段位未填')}</span><span>${account.skinCount ? `${account.skinCount} 皮肤` : ''}</span></div>
        <div class="row-price"><span class="p-main">${Number(account.salePrice) > 0 ? `¥${fmtMoney(account.salePrice)}` : `¥${fmtMoney(account.rentPrice)}<small> / 天</small>`}</span></div>
        <div class="row-action"><a class="btn btn-secondary btn-sm" href="#/account/${account.id}">查看</a></div>
      </article>`).join('');
      bindPlateImages(box);
    } catch (err) {
      body.querySelector('#fav-box').innerHTML = `<div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>`;
    }
  }

  async function renderNotices() {
    body.innerHTML = `<div class="list-filter">
      <label class="muted" for="notif-filter">筛选</label>
      <select class="select" id="notif-filter">
        <option value="">全部</option>
        <option value="0" ${state.notifFilter === '0' ? 'selected' : ''}>未读</option>
        <option value="1" ${state.notifFilter === '1' ? 'selected' : ''}>已读</option>
      </select>
      <button type="button" class="btn btn-secondary btn-sm" data-read-all>全部标为已读</button>
    </div><div id="notice-box"><div class="notice">读取中</div></div>`;
    body.querySelector('#notif-filter').addEventListener('change', (event) => {
      state.notifFilter = event.target.value;
      renderNotices();
    });
    body.querySelector('[data-read-all]').addEventListener('click', async () => {
      try {
        const count = await api.readAllNotifications();
        toast(`已标记 ${Number(count) || 0} 条为已读`, 'ok');
        refreshBadges();
        renderNotices();
      } catch (err) {
        toast(err.message || '操作失败', 'err');
      }
    });
    try {
      const page = await api.notifications({ pageNum: 1, pageSize: 50, readFlag: state.notifFilter });
      const box = body.querySelector('#notice-box');
      if (!page || !page.list || !page.list.length) {
        box.innerHTML = emptyState('没有通知', '订单状态变化时会在这里提醒。');
        return;
      }
      box.innerHTML = `<ul class="notice-list">${page.list.map((notice) => `<li>
        ${Number(notice.readFlag) === 0 ? '<span class="unread-dot" aria-label="未读"></span>' : '<span style="flex:0 0 6px"></span>'}
        <div class="notice-body">
          <div class="notice-title">${escapeHtml(notice.title)}</div>
          <div class="notice-meta">${escapeHtml(notificationTypeText(notice.type))} · ${fmtDate(notice.createTime)}${notice.orderNo ? ` · 订单号 <span class="mono">${escapeHtml(notice.orderNo)}</span>` : ''}</div>
          <div class="small" style="margin-top:4px;color:var(--ink-2)">${escapeHtml(notice.content || '')}</div>
        </div>
        <div class="notice-actions">
          ${Number(notice.readFlag) === 0 ? `<button type="button" class="btn-ghost btn-sm" data-read="${notice.id}">标为已读</button>` : ''}
        </div>
      </li>`).join('')}</ul>`;
      box.querySelectorAll('[data-read]').forEach((button) => {
        button.addEventListener('click', async () => {
          try {
            await api.readNotification(Number(button.dataset.read));
            refreshBadges();
            renderNotices();
          } catch (err) {
            toast(err.message || '操作失败', 'err');
          }
        });
      });
    } catch (err) {
      body.querySelector('#notice-box').innerHTML = `<div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>`;
    }
  }

  function renderProfile() {
    const current = session.user || {};
    body.innerHTML = `<div style="display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1fr);gap:40px" class="profile-grid">
      <section>
        <h2 class="block-title">基本资料</h2>
        <form id="profile-form" novalidate>
          <div class="field"><label for="pf-nickname">昵称</label><input class="input" id="pf-nickname" name="nickname" maxlength="20" value="${escapeHtml(current.nickname || '')}"></div>
          <div class="field"><label for="pf-phone">手机号</label><input class="input" id="pf-phone" name="phone" inputmode="numeric" value="${escapeHtml(current.phone || '')}"></div>
          <div class="field"><label for="pf-email">邮箱</label><input class="input" id="pf-email" name="email" type="email" value="${escapeHtml(current.email || '')}"></div>
          <div class="field"><label for="pf-bio">个人简介</label><textarea class="textarea" id="pf-bio" name="bio" maxlength="255">${escapeHtml(current.bio || '')}</textarea></div>
          <button class="btn" type="submit">保存资料</button>
        </form>
      </section>
      <section>
        <h2 class="block-title">修改密码</h2>
        <form id="password-form" novalidate>
          <div class="field"><label for="pw-old">原密码</label><input class="input" id="pw-old" name="oldPassword" type="password" autocomplete="current-password"></div>
          <div class="field"><label for="pw-new">新密码</label><input class="input" id="pw-new" name="newPassword" type="password" autocomplete="new-password" placeholder="6 至 20 个字符"></div>
          <div class="field"><label for="pw-new2">确认新密码</label><input class="input" id="pw-new2" name="newPassword2" type="password" autocomplete="new-password"></div>
          <button class="btn btn-secondary" type="submit">更新密码</button>
        </form>
        <hr class="hr">
        <p class="small muted">账号：<span class="mono">${escapeHtml(current.username || '')}</span></p>
        <p class="small muted">角色：${escapeHtml(roleText(current.role))} · 信用分 <span class="mono">${fmtInt(current.creditScore)}</span></p>
        <button type="button" class="btn btn-danger" data-logout style="margin-top:12px">退出登录</button>
      </section>
    </div>`;

    const profileForm = body.querySelector('#profile-form');
    profileForm.addEventListener('submit', async (event) => {
      event.preventDefault();
      const data = new URLSearchParams(new FormData(profileForm));
      const nickname = (data.get('nickname') || '').trim();
      const phone = (data.get('phone') || '').trim();
      const email = (data.get('email') || '').trim();
      const bio = (data.get('bio') || '').trim();
      if (!nickname) { toast('昵称不能为空', 'err'); return; }
      if (phone && !/^1\d{10}$/.test(phone)) { toast('手机号需为 11 位数字', 'err'); return; }
      if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) { toast('邮箱格式不正确', 'err'); return; }
      setLoading(true);
      try {
        const updated = await api.updateUser(session.user.id, { nickname, phone: phone || null, email: email || null, bio: bio || null });
        session.updateUser(updated);
        toast('资料已保存', 'ok');
      } catch (err) {
        toast(err.message || '保存失败', 'err');
      } finally {
        setLoading(false);
      }
    });

    const passwordForm = body.querySelector('#password-form');
    passwordForm.addEventListener('submit', async (event) => {
      event.preventDefault();
      const data = new URLSearchParams(new FormData(passwordForm));
      const oldPassword = data.get('oldPassword') || '';
      const newPassword = data.get('newPassword') || '';
      const newPassword2 = data.get('newPassword2') || '';
      if (!oldPassword) { toast('请输入原密码', 'err'); return; }
      if (newPassword.length < 6 || newPassword.length > 20) { toast('新密码需为 6 至 20 个字符', 'err'); return; }
      if (newPassword !== newPassword2) { toast('两次输入的新密码不一致', 'err'); return; }
      setLoading(true);
      try {
        await api.changePassword({ oldPassword, newPassword });
        passwordForm.reset();
        toast('密码已更新', 'ok');
      } catch (err) {
        toast(err.message || '修改失败', 'err');
      } finally {
        setLoading(false);
      }
    });

    body.querySelector('[data-logout]').addEventListener('click', async () => {
      try { await api.logout(); } catch (err) { /* 令牌无状态，忽略 */ }
      session.clear();
      toast('已退出登录', 'ok');
      navigate('#/market');
    });
  }

  async function refreshBadges() {
    try {
      const page = await api.notifications({ pageNum: 1, pageSize: 1, readFlag: 0 });
      const badge = root.querySelector('[data-badge="notices"]');
      if (badge) badge.textContent = page && Number(page.total) ? String(page.total) : '';
    } catch (err) {
      /* 未登录或服务不可用时忽略角标 */
    }
  }

  async function renderBody() {
    if (state.tab === 'listings') await renderListings();
    else if (state.tab === 'orders') await renderOrders();
    else if (state.tab === 'favorites') await renderFavorites();
    else if (state.tab === 'notices') await renderNotices();
    else renderProfile();
  }

  await renderBody();
  refreshBadges();
}
