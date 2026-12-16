/* 订单详情与状态操作 */

import { api, session } from '../api.js';
import {
  confirmDialog, escapeHtml, fmtDate, fmtMoney, icon, navigate, openModal,
  setLoading, stamps, toast, tradeTypeText,
} from '../ui.js';

function actionButtons(order, role) {
  const buttons = [];
  if (order.status === 'PENDING_PAYMENT' && role === 'buyer') {
    buttons.push('<button type="button" class="btn" data-action="pay">支付订单（模拟）</button>');
  }
  if ((order.status === 'PENDING_PAYMENT' || order.status === 'PAID') && (role === 'buyer' || role === 'seller')) {
    buttons.push('<button type="button" class="btn btn-secondary" data-action="cancel">取消订单</button>');
  }
  if (order.status === 'PAID' && (role === 'buyer' || role === 'seller')) {
    buttons.push('<button type="button" class="btn" data-action="confirm">确认交易</button>');
  }
  if (order.status === 'COMPLETED' && role === 'buyer' && !order.reviewed) {
    buttons.push('<button type="button" class="btn" data-action="review">评价这笔交易</button>');
  }
  return buttons.join('');
}

export async function renderOrder({ root, params }) {
  const id = Number(params[0]);
  setLoading(true);
  let order;
  try {
    order = await api.order(id);
  } catch (err) {
    root.innerHTML = `<div class="wrap"><div class="page-head"><h1>订单不存在</h1></div>
      <div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>
      <a class="btn btn-secondary" href="#/me">回到我的</a></div>`;
    setLoading(false);
    return;
  } finally {
    setLoading(false);
  }

  const userId = session.user ? Number(session.user.id) : 0;
  const role = Number(order.buyerId) === userId ? 'buyer' : Number(order.sellerId) === userId ? 'seller' : session.admin ? 'admin' : 'guest';
  if (role === 'guest') {
    root.innerHTML = `<div class="wrap"><div class="page-head"><h1>不能查看这笔订单</h1></div>
      <div class="notice notice-accent">订单只对买卖双方和管理员可见。</div>
      <a class="btn btn-secondary" href="#/market">回到市场</a></div>`;
    return;
  }

  const logs = Array.isArray(order.logs) ? order.logs : [];
  const rentInfo = order.tradeType === 'RENT' || Number(order.rentDays) > 0
    ? `${Number(order.rentDays) || 0} 天（${fmtDate(order.rentStartDate, false)} 至 ${fmtDate(order.rentEndDate, false)}）`
    : '不适用';

  root.innerHTML = `<div class="wrap">
    <nav class="crumbs"><a href="#/me">我的</a><span class="sep">/</span><span>订单 ${escapeHtml(order.orderNo)}</span></nav>
    <div class="order-head">
      <div>
        <p class="eyebrow"><span>ORDER</span> 交易订单 / ${escapeHtml(order.orderNo)}</p>
        <h1>${escapeHtml(order.accountTitle)}</h1>
        <p class="muted small" style="margin-top:4px">${escapeHtml(order.gameName || '')} · ${escapeHtml(tradeTypeText(order.tradeType))} · ${role === 'buyer' ? '你是买家' : role === 'seller' ? '你是卖家' : '管理员查看'}</p>
      </div>
      <div style="text-align:right">
        ${stamps.order(order.status)}
        <p class="muted small" style="margin-top:6px">创建于 ${fmtDate(order.createTime)}</p>
      </div>
    </div>

    <div class="order-layout">
      <div>
        <h2 class="block-title">交易记录</h2>
        ${logs.length ? `<ul class="timeline">
          ${logs.map((log) => `<li>
            <span class="t-time">${fmtDate(log.createTime)}</span>
            <span class="t-action">${escapeHtml(log.actionText || log.action)}</span>
            <span class="t-remark">${escapeHtml(log.remark || '')}${log.beforeStatus || log.afterStatus ? `（${escapeHtml(log.beforeStatus || '')} → ${escapeHtml(log.afterStatus || '')}）` : ''}</span>
          </li>`).join('')}
        </ul>` : '<div class="empty">暂无操作记录</div>'}
      </div>

      <div>
        <h2 class="block-title">订单摘要</h2>
        <dl class="summary-grid">
          <dt>账号</dt><dd><a class="link" href="#/account/${order.accountId}">${escapeHtml(order.accountTitle)}</a></dd>
          <dt>交易方式</dt><dd>${escapeHtml(tradeTypeText(order.tradeType))}${Number(order.rentDays) > 0 ? `，${rentInfo}` : ''}</dd>
          <dt>单价</dt><dd class="num">¥${fmtMoney(order.unitPrice)}${order.tradeType === 'RENT' ? ' / 天' : ''}</dd>
          <dt>押金</dt><dd class="num">${Number(order.deposit) > 0 ? `¥${fmtMoney(order.deposit)}` : '无'}</dd>
          <dt>订单金额</dt><dd class="num total">¥${fmtMoney(order.amount)}</dd>
          <dt>买家</dt><dd>${escapeHtml(order.buyerName || String(order.buyerId))}</dd>
          <dt>卖家</dt><dd>${escapeHtml(order.sellerName || String(order.sellerId))}</dd>
          <dt>支付方式</dt><dd>${order.payMethod === 'MOCK' ? '模拟支付' : order.payMethod || '未支付'}</dd>
          <dt>支付时间</dt><dd>${fmtDate(order.payTime)}</dd>
          <dt>完成时间</dt><dd>${fmtDate(order.finishTime)}</dd>
          ${order.cancelReason ? `<dt>取消原因</dt><dd>${escapeHtml(order.cancelReason)}</dd>` : ''}
        </dl>

        <div class="detail-actions">${actionButtons(order, role)}</div>

        ${order.reviewed ? '<div class="review-box"><strong>评价</strong><p class="muted small" style="margin-top:4px">这笔订单已经评价过，卖家信用分已同步。</p></div>' : ''}
        ${order.status === 'COMPLETED' && role === 'buyer' && !order.reviewed ? '<p class="detail-note">交易完成后可以给卖家一次评价，评价会折算为信用分。</p>' : ''}
        ${order.status === 'CANCELLED' ? '<p class="detail-note">订单已取消，账号在取消时已解锁，恢复在售。</p>' : ''}
        ${order.status === 'PENDING_PAYMENT' ? '<p class="detail-note">账号已锁定。未付款前可以取消，取消后账号回到在售。</p>' : ''}
      </div>
    </div>
  </div>`;

  root.querySelectorAll('[data-action]').forEach((button) => {
    button.addEventListener('click', () => {
      const action = button.dataset.action;
      if (action === 'pay') doPay(order, root, params);
      else if (action === 'cancel') doCancel(order, root, params);
      else if (action === 'confirm') doConfirm(order, root, params);
      else if (action === 'review') doReview(order, root, params);
    });
  });
}

async function doPay(order, root, params) {
  const ok = await confirmDialog({
    title: '支付订单',
    message: `这是模拟支付，将订单 ${order.orderNo} 的金额 ¥${fmtMoney(order.amount)} 记为已付款。不会产生真实扣款。`,
    okText: '确认支付',
  });
  if (!ok) return;
  setLoading(true);
  try {
    await api.payOrder(order.id, { payMethod: 'MOCK' });
    toast('已支付，等待确认交易', 'ok');
    renderOrder({ root, params });
  } catch (err) {
    toast(err.message || '支付失败', 'err');
  } finally {
    setLoading(false);
  }
}

function doCancel(order, root, params) {
  const body = `<form id="cancel-form" novalidate>
    <div class="field">
      <label for="cancel-reason">取消原因</label>
      <input class="input" id="cancel-reason" name="cancelReason" maxlength="200" placeholder="选填，例如 暂时不买了">
    </div>
    <p class="small muted">取消后订单关闭，账号恢复在售。</p>
    <div class="field-error" data-error="cancel"></div>
  </form>`;
  const modal = openModal({
    title: '取消订单',
    body,
    footer: '<button type="button" class="btn btn-secondary" data-close>再想想</button><button type="button" class="btn btn-danger" data-submit>确认取消</button>',
    onMount(dialog) {
      dialog.querySelector('[data-close]').addEventListener('click', () => modal.close());
      dialog.querySelector('[data-submit]').addEventListener('click', async () => {
        const reason = dialog.querySelector('#cancel-reason').value.trim();
        const submit = dialog.querySelector('[data-submit]');
        submit.disabled = true;
        setLoading(true);
        try {
          await api.cancelOrder(order.id, { cancelReason: reason || null });
          modal.close();
          toast('订单已取消，账号恢复在售', 'ok');
          renderOrder({ root, params });
        } catch (err) {
          dialog.querySelector('[data-error="cancel"]').textContent = err.message || '取消失败';
        } finally {
          setLoading(false);
          submit.disabled = false;
        }
      });
    },
  });
}

async function doConfirm(order, root, params) {
  const message = order.tradeType === 'RENT'
    ? '确认交易后，这笔租赁订单完成，账号解锁并恢复在售。'
    : '确认交易后，订单完成，账号标记为已售出。';
  const ok = await confirmDialog({ title: '确认交易', message, okText: '确认完成' });
  if (!ok) return;
  setLoading(true);
  try {
    await api.confirmOrder(order.id);
    toast('交易已完成', 'ok');
    renderOrder({ root, params });
  } catch (err) {
    toast(err.message || '确认失败', 'err');
  } finally {
    setLoading(false);
  }
}

function doReview(order, root, params) {
  let rating = 5;
  const body = `<form id="review-form" novalidate>
    <div class="field">
      <span class="field-label">评分</span>
      <div class="rating-stars" role="group" aria-label="评分">
        ${[1, 2, 3, 4, 5].map((n) => `<button type="button" data-rating="${n}" aria-pressed="${n === rating}">${n}</button>`).join('')}
      </div>
      <div class="hint">1 分最低，5 分最高。评价只针对这一笔交易。</div>
    </div>
    <div class="field">
      <label for="review-content">评价内容</label>
      <textarea class="textarea" id="review-content" name="content" maxlength="500" placeholder="选填，例如 交接顺利，描述一致。"></textarea>
    </div>
    <div class="check-row"><label><input type="checkbox" id="review-anonymous"> 匿名评价</label></div>
    <div class="field-error" data-error="review"></div>
  </form>`;
  const modal = openModal({
    title: '评价交易',
    body,
    footer: '<button type="button" class="btn btn-secondary" data-close>取消</button><button type="button" class="btn" data-submit>提交评价</button>',
    onMount(dialog) {
      dialog.querySelectorAll('[data-rating]').forEach((button) => {
        button.addEventListener('click', () => {
          rating = Number(button.dataset.rating);
          dialog.querySelectorAll('[data-rating]').forEach((item) => item.setAttribute('aria-pressed', String(item === button)));
        });
      });
      dialog.querySelector('[data-close]').addEventListener('click', () => modal.close());
      dialog.querySelector('[data-submit]').addEventListener('click', async () => {
        const content = dialog.querySelector('#review-content').value.trim();
        const anonymous = dialog.querySelector('#review-anonymous').checked;
        if (content.length > 500) {
          dialog.querySelector('[data-error="review"]').textContent = '评价不能超过 500 字';
          return;
        }
        const submit = dialog.querySelector('[data-submit]');
        submit.disabled = true;
        setLoading(true);
        try {
          await api.reviewOrder(order.id, { rating, content: content || null, anonymous });
          modal.close();
          toast('评价已提交', 'ok');
          renderOrder({ root, params });
        } catch (err) {
          dialog.querySelector('[data-error="review"]').textContent = err.message || '评价失败';
        } finally {
          setLoading(false);
          submit.disabled = false;
        }
      });
    },
  });
}
