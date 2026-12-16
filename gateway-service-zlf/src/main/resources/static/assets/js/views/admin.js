/* 管理台：审核、举报、用户、游戏与分类、数据 */

import { api, session } from '../api.js';
import {
  confirmDialog, emptyState, escapeHtml, fmtDate, fmtInt, fmtMoney, formValues,
  openModal, pagination, roleText, setLoading, stamps, toast, tradeTypeText,
} from '../ui.js';

const state = {
  tab: 'audit',
  auditPage: 1,
  reportStatus: 'PENDING',
  reportPage: 1,
  userKeyword: '',
  userStatus: '',
  userPage: 1,
};

let statsCharts = [];
let statsResizeBound = false;

function disposeStatsCharts() {
  statsCharts.forEach((chart) => {
    try { chart.dispose(); } catch (err) { /* ignore */ }
  });
  statsCharts = [];
}

function renderStatsCharts(gameCounts, orders) {
  if (!window.echarts) return;
  // MONO 黑白版：ECharts 只使用黑 / 灰阶，与全站视觉统一。
  const ink = '#0a0a0a';
  const muted = '#70706b';
  const line = '#deded8';
  const fontFamily = '"Inter", "Segoe UI", "Microsoft YaHei", "PingFang SC", sans-serif';
  const gamesEl = document.getElementById('chart-games');
  const ordersEl = document.getElementById('chart-orders');
  if (!gamesEl || !ordersEl) return;

  const games = [...gameCounts].sort((a, b) => Number(a.count) - Number(b.count));
  const maxCount = games.reduce((max, item) => Math.max(max, Number(item.count) || 0), 0);
  const gameChart = window.echarts.init(gamesEl, null, { renderer: 'canvas' });
  gameChart.setOption({
    animationDuration: 500,
    textStyle: { fontFamily, color: '#2b2b28' },
    grid: { left: 8, right: 34, top: 8, bottom: 8, containLabel: true },
    tooltip: {
      trigger: 'axis', axisPointer: { type: 'shadow' }, backgroundColor: ink, borderWidth: 0,
      textStyle: { color: '#f4f4ef', fontFamily },
    },
    xAxis: {
      type: 'value', minInterval: 1, axisLine: { show: false }, axisTick: { show: false },
      splitLine: { lineStyle: { color: line, type: 'dashed' } },
      axisLabel: { color: muted, fontFamily },
    },
    yAxis: {
      type: 'category', data: games.map((item) => item.gameName),
      axisLine: { lineStyle: { color: ink } }, axisTick: { show: false },
      axisLabel: { color: '#0a0a0a', fontSize: 12, fontFamily },
    },
    series: [{
      name: '在售数量', type: 'bar', barWidth: 14,
      data: games.map((item) => {
        const value = Number(item.count) || 0;
        return {
          value,
          itemStyle: { color: value === maxCount && maxCount > 0 ? '#0a0a0a' : '#a9a9a2' },
        };
      }),
      label: { show: true, position: 'right', color: '#0a0a0a', fontFamily, fontSize: 11 },
    }],
  });

  const statuses = [
    { name: '待付款', value: Number(orders.pendingPayment) || 0, itemStyle: { color: '#0a0a0a' } },
    { name: '已付款', value: Number(orders.paid) || 0, itemStyle: { color: '#3f3f3b' } },
    { name: '已完成', value: Number(orders.completed) || 0, itemStyle: { color: '#8a8a84' } },
    { name: '已取消', value: Number(orders.cancelled) || 0, itemStyle: { color: '#d5d5ce' } },
  ];
  const totalOrders = Number(orders.totalOrders) || 0;
  const orderChart = window.echarts.init(ordersEl, null, { renderer: 'canvas' });
  orderChart.setOption({
    animationDuration: 500,
    textStyle: { fontFamily, color: '#2b2b28' },
    tooltip: {
      trigger: 'item', formatter: '{b}：{c} 单（{d}%）', backgroundColor: ink, borderWidth: 0,
      textStyle: { color: '#f4f4ef', fontFamily },
    },
    legend: {
      bottom: 0, left: 'center', icon: 'rect', itemWidth: 10, itemHeight: 10, itemGap: 16,
      textStyle: { color: '#0a0a0a', fontSize: 12, fontFamily },
    },
    graphic: [
      { type: 'text', left: 'center', top: '35%', style: { text: String(totalOrders), fill: ink, font: '700 24px "Inter", "Microsoft YaHei", sans-serif', textAlign: 'center' }, silent: true },
      { type: 'text', left: 'center', top: '45%', style: { text: '订单总数', fill: muted, font: '12px "Inter", "Microsoft YaHei", sans-serif', textAlign: 'center' }, silent: true },
    ],
    series: [{
      name: '订单状态', type: 'pie', radius: ['50%', '70%'], center: ['50%', '42%'],
      itemStyle: { borderColor: '#ffffff', borderWidth: 2 },
      label: { show: false }, labelLine: { show: false },
      emphasis: { scaleSize: 4 },
      data: statuses,
    }],
  });

  statsCharts = [gameChart, orderChart];
  if (!statsResizeBound) {
    statsResizeBound = true;
    window.addEventListener('resize', () => {
      statsCharts.forEach((chart) => {
        try { chart.resize(); } catch (err) { /* ignore */ }
      });
    });
  }
}

const TABS = [
  ['audit', '待审核'],
  ['reports', '举报处理'],
  ['users', '用户'],
  ['catalog', '游戏与分类'],
  ['stats', '平台数据'],
];

function errorLine(name) {
  return `<div class="field-error" data-error="${name}"></div>`;
}

export async function renderAdmin({ root }) {
  state.tab = 'audit';
  root.innerHTML = `<div class="wrap">
    <div class="page-head">
      <div><p class="eyebrow"><span>05</span> ADMIN / 管理台</p><h1>管理台</h1><p class="sub">审核挂牌、处理举报、管理用户与游戏目录。所有操作都以管理员身份记录。</p></div>
      <div class="head-side"><span class="muted small">${escapeHtml(session.user.nickname || session.user.username)}</span></div>
    </div>
    <div class="tabs" role="tablist" aria-label="管理台">
      ${TABS.map(([key, label]) => `<button type="button" class="tab" role="tab" data-tab="${key}" aria-selected="${state.tab === key}">${label}</button>`).join('')}
    </div>
    <div id="admin-body" aria-live="polite"></div>
  </div>`;

  root.querySelectorAll('[data-tab]').forEach((button) => {
    button.addEventListener('click', () => {
      state.tab = button.dataset.tab;
      root.querySelectorAll('[data-tab]').forEach((item) => item.setAttribute('aria-selected', String(item === button)));
      renderBody();
    });
  });

  const body = root.querySelector('#admin-body');

  async function renderAudit() {
    body.innerHTML = '<div class="notice">读取待审核挂牌</div>';
    try {
      const page = await api.accounts({ pageNum: state.auditPage, pageSize: 10, status: 'WAIT_AUDIT' });
      const items = (page && page.list) || [];
      if (!items.length) {
        body.innerHTML = emptyState('没有待审核的挂牌', '卖家提交挂牌后会出现在这里。');
        return;
      }
      body.innerHTML = `<div class="table-wrap"><table class="data-table">
        <thead><tr><th>账号</th><th>价格</th><th>卖家</th><th>提交时间</th><th>操作</th></tr></thead>
        <tbody>${items.map((account) => `<tr>
          <td data-label="账号"><div class="cell-title"><a href="#/account/${account.id}">${escapeHtml(account.title)}</a></div>
            <p class="muted small">${escapeHtml(account.gameName || '')} · ${escapeHtml(account.serverName || '未填大区')} · ${escapeHtml(tradeTypeText(account.tradeType))}</p></td>
          <td data-label="价格" class="num">${Number(account.salePrice) > 0 ? `¥${fmtMoney(account.salePrice)}` : `¥${fmtMoney(account.rentPrice)} / 天`}</td>
          <td data-label="卖家" class="small">${escapeHtml(account.sellerName || String(account.sellerId))}</td>
          <td data-label="时间" class="small muted">${fmtDate(account.createTime)}</td>
          <td data-label="操作" class="actions">
            <button type="button" class="btn-ghost btn-sm" data-audit="pass" data-id="${account.id}">通过</button>
            <button type="button" class="btn-ghost btn-sm" data-audit="reject" data-id="${account.id}">驳回</button>
          </td></tr>`).join('')}</tbody>
      </table></div>${pagination(page)}`;
      bindPager(body, (num) => { state.auditPage = num; renderAudit(); });
      body.querySelectorAll('[data-audit]').forEach((button) => {
        button.addEventListener('click', () => auditModal(Number(button.dataset.id), button.dataset.audit === 'pass'));
      });
    } catch (err) {
      body.innerHTML = `<div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>`;
    }
  }

  function auditModal(id, pass) {
    const bodyHtml = `<form id="audit-form" novalidate>
      <p class="small muted" style="margin-bottom:14px">${pass ? '通过后，这条账号会立即进入市场在售。' : '驳回后，卖家可以修改并重新提交。'}</p>
      <div class="field">
        <label for="audit-remark">审核意见${pass ? '（可选）' : '（建议填写）'}</label>
        <input class="input" id="audit-remark" name="auditRemark" maxlength="200" placeholder="${pass ? '例如 资料完整，通过' : '例如 截图与描述不符，请补充'}">
      </div>
      <div class="field-error" data-error="audit"></div>
    </form>`;
    const modal = openModal({
      title: pass ? '审核通过' : '审核驳回',
      body: bodyHtml,
      footer: `<button type="button" class="btn btn-secondary" data-close>取消</button>
               <button type="button" class="btn ${pass ? '' : 'btn-danger'}" data-submit>${pass ? '确认通过' : '确认驳回'}</button>`,
      onMount(dialog) {
        dialog.querySelector('[data-close]').addEventListener('click', () => modal.close());
        dialog.querySelector('[data-submit]').addEventListener('click', async () => {
          const remark = dialog.querySelector('#audit-remark').value.trim();
          const submit = dialog.querySelector('[data-submit]');
          submit.disabled = true;
          setLoading(true);
          try {
            await api.auditAccount(id, { pass, auditRemark: remark || null });
            modal.close();
            toast(pass ? '已通过审核，账号进入在售' : '已驳回', 'ok');
            renderAudit();
          } catch (err) {
            dialog.querySelector('[data-error="audit"]').textContent = err.message || '操作失败';
          } finally {
            setLoading(false);
            submit.disabled = false;
          }
        });
      },
    });
  }

  async function renderReports() {
    body.innerHTML = `<div class="list-filter">
      <select class="select" id="report-status" aria-label="举报状态">
        <option value="PENDING" ${state.reportStatus === 'PENDING' ? 'selected' : ''}>待处理</option>
        <option value="HANDLED" ${state.reportStatus === 'HANDLED' ? 'selected' : ''}>已处理</option>
        <option value="" ${state.reportStatus === '' ? 'selected' : ''}>全部</option>
      </select>
    </div><div id="report-box"><div class="notice">读取中</div></div>`;
    body.querySelector('#report-status').addEventListener('change', (event) => {
      state.reportStatus = event.target.value;
      state.reportPage = 1;
      renderReports();
    });
    try {
      const page = await api.reports({ pageNum: state.reportPage, pageSize: 10, status: state.reportStatus });
      const box = body.querySelector('#report-box');
      const items = (page && page.list) || [];
      if (!items.length) {
        box.innerHTML = emptyState('没有举报记录', '买家在账号档案里举报后，会出现在这里。');
        return;
      }
      box.innerHTML = `<div class="table-wrap"><table class="data-table">
        <thead><tr><th>账号</th><th>类型</th><th>说明</th><th>举报人</th><th>状态</th><th>时间</th><th>操作</th></tr></thead>
        <tbody>${items.map((item) => `<tr>
          <td data-label="账号"><div class="cell-title"><a href="#/account/${item.accountId}">${escapeHtml(item.accountTitle || `账号 ${item.accountId}`)}</a></div></td>
          <td data-label="类型">${escapeHtml(item.reportType)}</td>
          <td data-label="说明" class="small">${escapeHtml(item.content || '未填写')}</td>
          <td data-label="举报人" class="small muted">${escapeHtml(item.reporterName || String(item.reporterId))}</td>
          <td data-label="状态">${stamps.report(item.status)}</td>
          <td data-label="时间" class="small muted">${fmtDate(item.createTime)}</td>
          <td data-label="操作" class="actions">${item.status === 'PENDING' ? `<button type="button" class="btn-ghost btn-sm" data-handle="${item.id}">处理</button>` : `<span class="small muted">${escapeHtml(item.handleRemark || '已处理')}</span>`}</td>
        </tr>`).join('')}</tbody>
      </table></div>${pagination(page)}`;
      bindPager(box, (num) => { state.reportPage = num; renderReports(); });
      box.querySelectorAll('[data-handle]').forEach((button) => {
        button.addEventListener('click', () => handleModal(Number(button.dataset.handle)));
      });
    } catch (err) {
      body.querySelector('#report-box').innerHTML = `<div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>`;
    }
  }

  function handleModal(id) {
    const modal = openModal({
      title: '处理举报',
      body: `<form id="handle-form" novalidate>
        <div class="field"><label for="handle-remark">处理说明</label>
          <textarea class="textarea" id="handle-remark" maxlength="200" placeholder="例如 已核实并下架该账号"></textarea></div>
        <div class="field-error" data-error="handle"></div></form>`,
      footer: '<button type="button" class="btn btn-secondary" data-close>取消</button><button type="button" class="btn" data-submit>标记已处理</button>',
      onMount(dialog) {
        dialog.querySelector('[data-close]').addEventListener('click', () => modal.close());
        dialog.querySelector('[data-submit]').addEventListener('click', async () => {
          const remark = dialog.querySelector('#handle-remark').value.trim();
          if (!remark) {
            dialog.querySelector('[data-error="handle"]').textContent = '请填写处理说明';
            return;
          }
          const submit = dialog.querySelector('[data-submit]');
          submit.disabled = true;
          setLoading(true);
          try {
            await api.handleReport(id, { handleRemark: remark });
            modal.close();
            toast('举报已处理', 'ok');
            renderReports();
          } catch (err) {
            dialog.querySelector('[data-error="handle"]').textContent = err.message || '操作失败';
          } finally {
            setLoading(false);
            submit.disabled = false;
          }
        });
      },
    });
  }

  async function renderUsers() {
    body.innerHTML = `<div class="list-filter">
      <input class="input" id="user-keyword" placeholder="用户名 / 昵称 / 手机号" value="${escapeHtml(state.userKeyword)}">
      <select class="select" id="user-status" aria-label="用户状态">
        <option value="">全部状态</option>
        <option value="1" ${state.userStatus === '1' ? 'selected' : ''}>启用</option>
        <option value="0" ${state.userStatus === '0' ? 'selected' : ''}>禁用</option>
      </select>
      <button type="button" class="btn btn-secondary btn-sm" data-search>查询</button>
    </div><div id="user-box"><div class="notice">读取中</div></div>`;
    body.querySelector('[data-search]').addEventListener('click', () => {
      state.userKeyword = body.querySelector('#user-keyword').value.trim();
      state.userStatus = body.querySelector('#user-status').value;
      state.userPage = 1;
      renderUsers();
    });
    body.querySelector('#user-keyword').addEventListener('keydown', (event) => {
      if (event.key === 'Enter') body.querySelector('[data-search]').click();
    });
    try {
      const page = await api.listUsers({ pageNum: state.userPage, pageSize: 10, keyword: state.userKeyword, status: state.userStatus });
      const box = body.querySelector('#user-box');
      const items = (page && page.list) || [];
      if (!items.length) {
        box.innerHTML = emptyState('没有匹配的用户', '换一个关键词再试。');
        return;
      }
      box.innerHTML = `<div class="table-wrap"><table class="data-table">
        <thead><tr><th>用户</th><th>角色</th><th>状态</th><th>信用分</th><th>注册时间</th><th>操作</th></tr></thead>
        <tbody>${items.map((user) => `<tr>
          <td data-label="用户"><div class="cell-title">${escapeHtml(user.nickname || user.username)}</div>
            <p class="muted small mono">${escapeHtml(user.username)} · ${escapeHtml(user.phone || '未填手机号')}</p></td>
          <td data-label="角色">${escapeHtml(roleText(user.role))}</td>
          <td data-label="状态">${stamps.user(user.status)}</td>
          <td data-label="信用分" class="num">${fmtInt(user.creditScore)}</td>
          <td data-label="注册时间" class="small muted">${fmtDate(user.createTime)}</td>
          <td data-label="操作" class="actions">
            <button type="button" class="btn-ghost btn-sm" data-logs="${user.id}">登录日志</button>
            <button type="button" class="btn-ghost btn-sm" data-toggle-status="${user.id}" data-status="${Number(user.status) === 1 ? 0 : 1}">${Number(user.status) === 1 ? '禁用' : '启用'}</button>
          </td></tr>`).join('')}</tbody>
      </table></div>${pagination(page)}`;
      bindPager(box, (num) => { state.userPage = num; renderUsers(); });
      box.querySelectorAll('[data-logs]').forEach((button) => {
        button.addEventListener('click', () => showLoginLogs(Number(button.dataset.logs)));
      });
      box.querySelectorAll('[data-toggle-status]').forEach((button) => {
        button.addEventListener('click', () => toggleUserStatus(Number(button.dataset.toggleStatus), Number(button.dataset.status)));
      });
    } catch (err) {
      body.querySelector('#user-box').innerHTML = `<div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>`;
    }
  }

  async function toggleUserStatus(id, status) {
    const ok = await confirmDialog({
      title: status === 0 ? '禁用用户' : '启用用户',
      message: status === 0 ? '禁用后该用户不能登录，也不能发布账号或下单。' : '启用后该用户可以正常使用。',
      okText: status === 0 ? '确认禁用' : '确认启用',
      danger: status === 0,
    });
    if (!ok) return;
    try {
      await api.setUserStatus(id, status);
      toast(status === 0 ? '已禁用' : '已启用', 'ok');
      renderUsers();
    } catch (err) {
      toast(err.message || '操作失败', 'err');
    }
  }

  async function showLoginLogs(id) {
    const bodyHtml = '<div class="notice">读取登录日志</div>';
    const modal = openModal({ title: '登录日志', body: bodyHtml, wide: true });
    try {
      const page = await api.loginLogs(id, { pageNum: 1, pageSize: 50 });
      const items = (page && page.list) || [];
      if (!items.length) {
        modal.dialog.querySelector('.modal-body').innerHTML = '<div class="empty">没有登录记录</div>';
        return;
      }
      modal.dialog.querySelector('.modal-body').innerHTML = `<table class="data-table">
        <thead><tr><th>时间</th><th>用户名</th><th>IP</th><th>结果</th></tr></thead>
        <tbody>${items.map((log) => `<tr>
          <td data-label="时间" class="small">${fmtDate(log.loginTime)}</td>
          <td data-label="用户名" class="mono">${escapeHtml(log.username || '')}</td>
          <td data-label="IP" class="small muted">${escapeHtml(log.loginIp || '')}</td>
          <td data-label="结果">${Number(log.success) === 1 ? '<span class="stamp stamp-on">成功</span>' : `<span class="stamp stamp-accent">失败</span> <span class="small muted">${escapeHtml(log.failReason || '')}</span>`}</td>
        </tr>`).join('')}</tbody></table>`;
    } catch (err) {
      modal.dialog.querySelector('.modal-body').innerHTML = `<div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>`;
    }
  }

  async function renderCatalog() {
    body.innerHTML = '<div class="notice">读取游戏与分类</div>';
    try {
      const [games, categories] = await Promise.all([api.games(), api.categories()]);
      body.innerHTML = `<div style="display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1fr);gap:36px" class="catalog-grid">
        <section>
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px">
            <h2 class="block-title" style="margin:0">游戏</h2>
            <button type="button" class="btn btn-secondary btn-sm" data-new-game>新增游戏</button>
          </div>
          <div class="table-wrap"><table class="data-table">
            <thead><tr><th>游戏</th><th>分类</th><th>平台</th><th>状态</th><th>操作</th></tr></thead>
            <tbody>${games.map((game) => `<tr>
              <td data-label="游戏"><div class="cell-title">${escapeHtml(game.name)}</div><p class="muted small">${escapeHtml(game.publisher || '')}</p></td>
              <td data-label="分类" class="small">${escapeHtml(game.categoryName || '')}</td>
              <td data-label="平台" class="small">${escapeHtml(game.platforms || '')}</td>
              <td data-label="状态">${Number(game.status) === 1 ? '<span class="stamp stamp-on">上架</span>' : '<span class="stamp stamp-off">下架</span>'}</td>
              <td data-label="操作" class="actions"><button type="button" class="btn-ghost btn-sm" data-edit-game="${game.id}">编辑</button></td>
            </tr>`).join('')}</tbody>
          </table></div>
        </section>
        <section>
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px">
            <h2 class="block-title" style="margin:0">分类</h2>
            <button type="button" class="btn btn-secondary btn-sm" data-new-category>新增分类</button>
          </div>
          <div class="table-wrap"><table class="data-table">
            <thead><tr><th>分类</th><th>编码</th><th>排序</th><th>状态</th><th>操作</th></tr></thead>
            <tbody>${categories.map((item) => `<tr>
              <td data-label="分类"><div class="cell-title">${escapeHtml(item.name)}</div><p class="muted small">${escapeHtml(item.description || '')}</p></td>
              <td data-label="编码" class="mono small">${escapeHtml(item.code)}</td>
              <td data-label="排序" class="num">${fmtInt(item.sort)}</td>
              <td data-label="状态">${Number(item.status) === 1 ? '<span class="stamp stamp-on">启用</span>' : '<span class="stamp stamp-off">停用</span>'}</td>
              <td data-label="操作" class="actions"><button type="button" class="btn-ghost btn-sm" data-edit-category="${item.id}">编辑</button></td>
            </tr>`).join('')}</tbody>
          </table></div>
        </section>
      </div>`;

      body.querySelector('[data-new-game]').addEventListener('click', () => gameModal(null, categories));
      body.querySelectorAll('[data-edit-game]').forEach((button) => {
        button.addEventListener('click', () => gameModal(games.find((item) => Number(item.id) === Number(button.dataset.editGame)), categories));
      });
      body.querySelector('[data-new-category]').addEventListener('click', () => categoryModal(null));
      body.querySelectorAll('[data-edit-category]').forEach((button) => {
        button.addEventListener('click', () => categoryModal(categories.find((item) => Number(item.id) === Number(button.dataset.editCategory))));
      });
    } catch (err) {
      body.innerHTML = `<div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>`;
    }
  }

  function gameModal(game, categories) {
    const current = game || { categoryId: categories[0] ? categories[0].id : '', status: 1 };
    const bodyHtml = `<form id="game-form" novalidate>
      <div class="form-grid">
        <div class="field"><label for="g-name">游戏名称</label><input class="input" id="g-name" name="name" maxlength="50" value="${escapeHtml(current.name || '')}">${errorLine('name')}</div>
        <div class="field"><label for="g-category">分类</label><select class="select" id="g-category" name="categoryId">${categories.map((item) => `<option value="${item.id}" ${String(current.categoryId) === String(item.id) ? 'selected' : ''}>${escapeHtml(item.name)}</option>`).join('')}</select></div>
        <div class="field"><label for="g-publisher">发行商</label><input class="input" id="g-publisher" name="publisher" maxlength="100" value="${escapeHtml(current.publisher || '')}"></div>
        <div class="field"><label for="g-platforms">平台</label><input class="input" id="g-platforms" name="platforms" maxlength="50" placeholder="例如 安卓,iOS" value="${escapeHtml(current.platforms || '')}"></div>
        <div class="field span-2"><label for="g-desc">简介</label><input class="input" id="g-desc" name="description" maxlength="500" value="${escapeHtml(current.description || '')}"></div>
        <div class="field"><label for="g-hot">热度</label><input class="input" id="g-hot" name="hotScore" type="number" min="0" value="${escapeHtml(current.hotScore || 0)}"></div>
        <div class="field"><label for="g-status">状态</label><select class="select" id="g-status" name="status"><option value="1" ${Number(current.status) !== 0 ? 'selected' : ''}>上架</option><option value="0" ${Number(current.status) === 0 ? 'selected' : ''}>下架</option></select></div>
        <div class="field span-2"><label for="g-cover">封面地址</label><input class="input" id="g-cover" name="coverUrl" maxlength="500" placeholder="选填，http(s) 地址" value="${escapeHtml(current.coverUrl || '')}"></div>
      </div>
      <div class="field-error" data-error="game"></div>
    </form>`;
    const modal = openModal({
      title: game ? '编辑游戏' : '新增游戏',
      body: bodyHtml,
      footer: `<button type="button" class="btn btn-secondary" data-close>取消</button><button type="button" class="btn" data-submit>保存</button>`,
      onMount(dialog) {
        dialog.querySelector('[data-close]').addEventListener('click', () => modal.close());
        dialog.querySelector('[data-submit]').addEventListener('click', async () => {
          const form = dialog.querySelector('#game-form');
          const data = formValues(form);
          if (!String(data.name || '').trim()) {
            dialog.querySelector('[data-error="game"]').textContent = '游戏名称不能为空';
            return;
          }
          const payload = {
            categoryId: Number(data.categoryId),
            name: String(data.name).trim(),
            publisher: String(data.publisher || '').trim() || null,
            platforms: String(data.platforms || '').trim() || null,
            description: String(data.description || '').trim() || null,
            coverUrl: String(data.coverUrl || '').trim() || null,
            hotScore: Number(data.hotScore) || 0,
            status: Number(data.status),
          };
          const submit = dialog.querySelector('[data-submit]');
          submit.disabled = true;
          setLoading(true);
          try {
            if (game) await api.updateGame(game.id, payload);
            else await api.createGame(payload);
            modal.close();
            toast('已保存', 'ok');
            renderCatalog();
          } catch (err) {
            dialog.querySelector('[data-error="game"]').textContent = err.message || '保存失败';
          } finally {
            setLoading(false);
            submit.disabled = false;
          }
        });
      },
    });
  }

  function categoryModal(category) {
    const current = category || { status: 1, sort: 0 };
    const bodyHtml = `<form id="category-form" novalidate>
      <div class="form-grid">
        <div class="field"><label for="c-name">分类名称</label><input class="input" id="c-name" name="name" maxlength="50" value="${escapeHtml(current.name || '')}"></div>
        <div class="field"><label for="c-code">分类编码</label><input class="input" id="c-code" name="code" maxlength="30" placeholder="例如 MOBA" value="${escapeHtml(current.code || '')}"></div>
        <div class="field span-2"><label for="c-desc">描述</label><input class="input" id="c-desc" name="description" maxlength="255" value="${escapeHtml(current.description || '')}"></div>
        <div class="field"><label for="c-sort">排序</label><input class="input" id="c-sort" name="sort" type="number" value="${escapeHtml(current.sort || 0)}"></div>
        <div class="field"><label for="c-status">状态</label><select class="select" id="c-status" name="status"><option value="1" ${Number(current.status) !== 0 ? 'selected' : ''}>启用</option><option value="0" ${Number(current.status) === 0 ? 'selected' : ''}>停用</option></select></div>
      </div>
      <div class="field-error" data-error="category"></div>
    </form>`;
    const modal = openModal({
      title: category ? '编辑分类' : '新增分类',
      body: bodyHtml,
      footer: `<button type="button" class="btn btn-secondary" data-close>取消</button><button type="button" class="btn" data-submit>保存</button>`,
      onMount(dialog) {
        dialog.querySelector('[data-close]').addEventListener('click', () => modal.close());
        dialog.querySelector('[data-submit]').addEventListener('click', async () => {
          const form = dialog.querySelector('#category-form');
          const data = formValues(form);
          if (!String(data.name || '').trim() || !String(data.code || '').trim()) {
            dialog.querySelector('[data-error="category"]').textContent = '名称与编码不能为空';
            return;
          }
          const payload = {
            name: String(data.name).trim(),
            code: String(data.code).trim(),
            description: String(data.description || '').trim() || null,
            sort: Number(data.sort) || 0,
            status: Number(data.status),
          };
          const submit = dialog.querySelector('[data-submit]');
          submit.disabled = true;
          setLoading(true);
          try {
            if (category) await api.updateCategory(category.id, payload);
            else await api.createCategory(payload);
            modal.close();
            toast('已保存', 'ok');
            renderCatalog();
          } catch (err) {
            dialog.querySelector('[data-error="category"]').textContent = err.message || '保存失败';
          } finally {
            setLoading(false);
            submit.disabled = false;
          }
        });
      },
    });
  }

  async function renderStats() {
    disposeStatsCharts();
    body.innerHTML = '<div class="notice">读取平台数据</div>';
    try {
      const [users, accounts, orders] = await Promise.all([
        api.userStatistics(), api.accountStatistics(), api.orderStatistics(),
      ]);
      const gameCounts = (accounts && accounts.gameCounts) || [];
      body.innerHTML = `<section style="margin-bottom:28px">
        <h2 class="block-title">用户</h2>
        <div class="stat-grid">
          <div class="stat-cell"><div class="s-label">用户总数</div><div class="s-value">${fmtInt(users.totalUsers)}</div><div class="s-sub">普通用户 ${fmtInt(users.userCount)}</div></div>
          <div class="stat-cell"><div class="s-label">启用</div><div class="s-value">${fmtInt(users.enabledUsers)}</div><div class="s-sub">禁用 ${fmtInt(users.disabledUsers)}</div></div>
          <div class="stat-cell"><div class="s-label">管理员</div><div class="s-value">${fmtInt(users.adminCount)}</div><div class="s-sub">今日注册 ${fmtInt(users.todayRegistered)}</div></div>
          <div class="stat-cell"><div class="s-label">普通用户</div><div class="s-value">${fmtInt(users.userCount)}</div><div class="s-sub">含卖家与买家</div></div>
        </div>
      </section>
      <section style="margin-bottom:28px">
        <h2 class="block-title">账号挂牌</h2>
        <div class="stat-grid">
          <div class="stat-cell"><div class="s-label">挂牌总数</div><div class="s-value">${fmtInt(accounts.total)}</div><div class="s-sub">今日新增 ${fmtInt(accounts.todayPublished)}</div></div>
          <div class="stat-cell"><div class="s-label">在售</div><div class="s-value">${fmtInt(accounts.onSale)}</div><div class="s-sub">待审核 ${fmtInt(accounts.waitAudit)}</div></div>
          <div class="stat-cell"><div class="s-label">锁定 / 售出</div><div class="s-value">${fmtInt(accounts.locked)} / ${fmtInt(accounts.sold)}</div><div class="s-sub">已下架 ${fmtInt(accounts.offline)}</div></div>
          <div class="stat-cell"><div class="s-label">浏览 / 收藏</div><div class="s-value">${fmtInt(accounts.totalViewCount)} / ${fmtInt(accounts.totalFavoriteCount)}</div><div class="s-sub">全平台累计</div></div>
        </div>
      </section>
      <section style="margin-bottom:28px">
        <h2 class="block-title">订单</h2>
        <div class="stat-grid">
          <div class="stat-cell"><div class="s-label">订单总数</div><div class="s-value">${fmtInt(orders.totalOrders)}</div><div class="s-sub">今日新增 ${fmtInt(orders.todayOrders)}</div></div>
          <div class="stat-cell"><div class="s-label">已完成</div><div class="s-value">${fmtInt(orders.completed)}</div><div class="s-sub">已取消 ${fmtInt(orders.cancelled)}</div></div>
          <div class="stat-cell"><div class="s-label">待付款 / 已付款</div><div class="s-value">${fmtInt(orders.pendingPayment)} / ${fmtInt(orders.paid)}</div><div class="s-sub">当前进行中</div></div>
          <div class="stat-cell"><div class="s-label">累计完成金额</div><div class="s-value">¥${fmtMoney(orders.totalAmount)}</div><div class="s-sub">今日 ¥${fmtMoney(orders.todayAmount)}</div></div>
        </div>
      </section>
      <section>
        <h2 class="block-title">数据可视化</h2>
        <p class="sub" style="margin-bottom:12px;color:var(--muted);font-size:13px">数据来自用户、商品（账号）与订单三个服务的统计接口，图表由 ECharts 5.6 在浏览器本地渲染，不使用外部数据源。</p>
        <div class="chart-grid">
          <div class="chart-card">
            <h3 class="sub-title">各游戏在售账号数量</h3>
            <div class="chart" id="chart-games" role="img" aria-label="各游戏在售账号数量条形图"></div>
          </div>
          <div class="chart-card">
            <h3 class="sub-title">订单状态分布</h3>
            <div class="chart" id="chart-orders" role="img" aria-label="订单状态分布环形图"></div>
          </div>
        </div>
      </section>`;
      renderStatsCharts(gameCounts, orders);
    } catch (err) {
      body.innerHTML = `<div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>`;
    }
  }

  function bindPager(container, onChange) {
    container.querySelectorAll('[data-page]').forEach((button) => {
      button.addEventListener('click', () => {
        const num = Number(button.dataset.page);
        if (Number.isFinite(num) && num > 0) onChange(num);
      });
    });
  }

  async function renderBody() {
    disposeStatsCharts();
    if (state.tab === 'audit') await renderAudit();
    else if (state.tab === 'reports') await renderReports();
    else if (state.tab === 'users') await renderUsers();
    else if (state.tab === 'catalog') await renderCatalog();
    else await renderStats();
  }

  await renderBody();
}
