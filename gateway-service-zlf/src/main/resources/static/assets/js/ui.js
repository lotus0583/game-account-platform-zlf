/* 界面工具：转义、格式化、图版、状态标签、分页、弹窗、消息提示。 */

export function escapeHtml(value) {
  if (value === undefined || value === null) return '';
  return String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function safeUrl(url) {
  if (!url || typeof url !== 'string') return '';
  const text = url.trim();
  if (/^https?:\/\//i.test(text)) return text;
  if (/^\/[^/]/.test(text)) return text;
  return '';
}

export function fmtMoney(value) {
  const num = Number(value);
  if (!Number.isFinite(num)) return '0.00';
  return num.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

export function fmtInt(value) {
  const num = Number(value);
  if (!Number.isFinite(num)) return '0';
  return num.toLocaleString('zh-CN');
}

export function fmtDate(value, withTime = true) {
  if (!value) return '暂无';
  const text = String(value);
  if (/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}/.test(text)) {
    return withTime ? text.slice(0, 16) : text.slice(0, 10);
  }
  return text.length > 16 ? text.slice(0, 16) : text;
}

export function toNumber(value) {
  if (value === '' || value === null || value === undefined) return null;
  const num = Number(value);
  return Number.isFinite(num) ? num : null;
}

export function linesToArray(text) {
  return String(text || '')
    .split(/\r?\n|,/)
    .map((item) => item.trim())
    .filter(Boolean);
}

/* ------------------------------ 状态文本 ------------------------------ */

const ACCOUNT_STATUS = {
  WAIT_AUDIT: ['待审核', 'stamp-wait'],
  ON_SALE: ['在售', 'stamp-on'],
  LOCKED: ['已锁定', 'stamp-lock'],
  SOLD: ['已售出', 'stamp-sold'],
  OFFLINE: ['已下架', 'stamp-off'],
};
const AUDIT_STATUS = {
  WAIT: ['待审核', 'stamp-wait'],
  PASS: ['审核通过', 'stamp-on'],
  REJECT: ['审核驳回', 'stamp-accent'],
};
const ORDER_STATUS = {
  PENDING_PAYMENT: ['待付款', 'stamp-wait'],
  PAID: ['已付款待交易', 'stamp-lock'],
  COMPLETED: ['已完成', 'stamp-done'],
  CANCELLED: ['已取消', 'stamp-cancel'],
};
const REPORT_STATUS = {
  PENDING: ['待处理', 'stamp-wait'],
  HANDLED: ['已处理', 'stamp-on'],
};
const TRADE_TYPE = { SALE: '出售', RENT: '出租', BOTH: '出售或出租', sale: '购买', rent: '租赁' };
const CONTACT_TYPE = { WECHAT: '微信', QQ: 'QQ', PHONE: '手机号' };
const ROLE = { USER: '普通用户', ADMIN: '管理员' };
const NOTIFICATION_TYPE = {
  ORDER_CREATED: '新订单',
  ORDER_PAID: '订单付款',
  ORDER_CANCELLED: '订单取消',
  ORDER_COMPLETED: '订单完成',
  REVIEW: '交易评价',
};

export function statusStamp(map, key, fallback = '未知') {
  const item = map[key];
  if (!item) return `<span class="stamp stamp-off">${escapeHtml(fallback)}</span>`;
  return `<span class="stamp ${item[1]}">${escapeHtml(item[0])}</span>`;
}

export const stamps = {
  account: (key) => statusStamp(ACCOUNT_STATUS, key),
  audit: (key) => statusStamp(AUDIT_STATUS, key),
  order: (key) => statusStamp(ORDER_STATUS, key),
  report: (key) => statusStamp(REPORT_STATUS, key),
  user: (status) => (Number(status) === 1
    ? '<span class="stamp stamp-on">启用</span>'
    : '<span class="stamp stamp-off">禁用</span>'),
  auditRemark: (key) => statusStamp(AUDIT_STATUS, key),
};

export function tradeTypeText(key) { return TRADE_TYPE[key] || key || '暂无'; }
export function contactTypeText(key) { return CONTACT_TYPE[key] || key || '暂无'; }
export function roleText(key) { return ROLE[key] || key || '暂无'; }
export function notificationTypeText(key) { return NOTIFICATION_TYPE[key] || key || '通知'; }
export function accountStatusText(key) { return (ACCOUNT_STATUS[key] || [key || '未知'])[0]; }
export function orderStatusText(key) { return (ORDER_STATUS[key] || [key || '未知'])[0]; }

export function ratingText(value) {
  const num = Number(value);
  if (!Number.isFinite(num)) return '暂无评分';
  return `${num.toFixed(2)} / 5`;
}

/* ------------------------------ 图版 ------------------------------ */

function plateSeed(account) {
  const gameId = Number(account && account.gameId);
  if (Number.isFinite(gameId) && gameId > 0) return (gameId % 8) + 1;
  const id = Number(account && account.id);
  if (Number.isFinite(id) && id > 0) return (id % 8) + 1;
  return 0;
}

function plateNo(account) {
  const listing = (account && (account.listingNo || '')) || '';
  if (listing.length >= 6) return `NO.${listing.slice(-6)}`;
  const id = Number(account && account.id);
  return `NO.${String(Number.isFinite(id) ? id : 0).padStart(4, '0')}`;
}

export function plate(account, options = {}) {
  const seed = plateSeed(account);
  const image = safeUrl(options.image || (account && (account.coverImage || (account.images || [])[0])));
  const gameName = (account && account.gameName) || '账号';
  const mark = options.full ? gameName : gameName.slice(0, 1);
  const markClass = options.full ? 'plate-mark plate-mark-full' : 'plate-mark';
  const level = account && account.accountLevel ? `Lv.${account.accountLevel}` : '';
  const rank = (account && account.rankTitle) || '';
  const media = image
    ? `<img src="${escapeHtml(image)}" alt="" loading="lazy" data-plate-image>`
    : '';
  return `<div class="plate" data-g="${seed}">
    <div class="plate-inner">
      <span class="plate-no">${escapeHtml(plateNo(account))}</span>
      <span class="${markClass}" aria-hidden="true">${escapeHtml(mark)}</span>
      <span class="plate-foot"><span>${escapeHtml(level)}</span><span>${escapeHtml(rank)}</span></span>
    </div>
    ${media}
  </div>`;
}

export function bindPlateImages(root = document) {
  root.querySelectorAll('img[data-plate-image]').forEach((img) => {
    const handleError = () => {
      const thumb = img.closest('.thumb');
      if (thumb) {
        const wrap = thumb.parentElement;
        thumb.remove();
        if (wrap && !wrap.querySelector('.thumb')) wrap.remove();
      } else {
        img.remove();
      }
    };
    // 有些远程图片在监听器挂载前就已失败，直接按失败处理，避免留下空框
    if (img.complete && img.naturalWidth === 0) {
      handleError();
      return;
    }
    img.addEventListener('error', handleError, { once: true });
  });
}

/* ------------------------------ 结构片段 ------------------------------ */

export function emptyState(title, text, action = '') {
  return `<div class="empty"><span class="empty-title">${escapeHtml(title)}</span>${escapeHtml(text || '')}${action}</div>`;
}

export function pagination(page) {
  if (!page || !page.total) return '';
  const current = Number(page.pageNum) || 1;
  const pages = Number(page.pages) || 1;
  const numbers = [];
  const from = Math.max(1, current - 2);
  const to = Math.min(pages, from + 4);
  for (let i = from; i <= Math.max(from, to); i += 1) numbers.push(i);
  return `<nav class="pagination" aria-label="分页">
    <button class="page-btn" data-page="${current - 1}" ${current <= 1 ? 'disabled' : ''} aria-label="上一页">上一页</button>
    <span class="pages">${numbers.map((n) => `<button class="page-btn" data-page="${n}" ${n === current ? 'aria-current="true"' : ''}>${n}</button>`).join('')}</span>
    <button class="page-btn" data-page="${current + 1}" ${current >= pages ? 'disabled' : ''} aria-label="下一页">下一页</button>
    <span class="page-info">共 ${fmtInt(page.total)} 条 / ${fmtInt(pages)} 页</span>
  </nav>`;
}

let loadingCount = 0;
export function setLoading(on) {
  const bar = document.getElementById('loading-bar');
  if (!bar) return;
  loadingCount = Math.max(0, loadingCount + (on ? 1 : -1));
  if (loadingCount > 0) {
    bar.classList.remove('done');
    bar.classList.add('on');
  } else {
    bar.classList.remove('on');
    bar.classList.add('done');
    window.setTimeout(() => bar.classList.remove('done'), 260);
  }
}

/* ------------------------------ 消息与弹窗 ------------------------------ */

export function toast(message, type = 'info') {
  const stack = document.getElementById('toast-stack');
  if (!stack) return;
  const el = document.createElement('div');
  const cls = type === 'ok' ? 'toast toast-ok' : type === 'err' ? 'toast toast-err' : 'toast';
  el.className = cls;
  el.textContent = message;
  stack.appendChild(el);
  window.setTimeout(() => {
    el.style.opacity = '0';
    el.style.transition = 'opacity .18s ease';
    window.setTimeout(() => el.remove(), 200);
  }, 3200);
}

export function openModal({ title, body, footer = '', wide = false, onMount }) {
  const root = document.getElementById('modal-root');
  const overlay = document.createElement('div');
  overlay.className = 'modal-overlay';
  overlay.innerHTML = `<div class="modal ${wide ? 'modal-wide' : ''}" role="dialog" aria-modal="true" aria-label="${escapeHtml(title)}">
    <div class="modal-head">
      <h2>${escapeHtml(title)}</h2>
      <button class="modal-close" type="button" aria-label="关闭">${icon('close')}</button>
    </div>
    <div class="modal-body">${body}</div>
    ${footer ? `<div class="modal-foot">${footer}</div>` : ''}
  </div>`;
  root.appendChild(overlay);
  document.body.style.overflow = 'hidden';
  const dialog = overlay.querySelector('.modal');
  const previous = document.activeElement;

  const close = () => {
    overlay.remove();
    document.body.style.overflow = '';
    document.removeEventListener('keydown', onKey);
    if (previous && previous.focus) previous.focus();
  };
  const onKey = (event) => {
    if (event.key === 'Escape') {
      event.preventDefault();
      close();
    }
    if (event.key === 'Tab') {
      const focusables = dialog.querySelectorAll('button, [href], input, select, textarea, [tabindex]:not([tabindex="-1"])');
      if (!focusables.length) return;
      const first = focusables[0];
      const last = focusables[focusables.length - 1];
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last.focus();
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first.focus();
      }
    }
  };
  overlay.querySelector('.modal-close').addEventListener('click', close);
  overlay.addEventListener('mousedown', (event) => {
    if (event.target === overlay) close();
  });
  document.addEventListener('keydown', onKey);
  if (onMount) onMount(dialog, close);
  const target = dialog.querySelector('input, select, textarea, button.btn');
  if (target) target.focus();
  return { dialog, close };
}

export function confirmDialog({ title = '确认操作', message, okText = '确认', danger = false }) {
  return new Promise((resolve) => {
    const { dialog, close } = openModal({
      title,
      body: `<p style="font-size:14px;color:var(--ink-2);white-space:pre-wrap">${escapeHtml(message || '')}</p>`,
      footer: `<button type="button" class="btn btn-secondary" data-close>取消</button>
               <button type="button" class="btn ${danger ? 'btn-danger' : ''}" data-ok>${escapeHtml(okText)}</button>`,
    });
    dialog.querySelector('[data-close]').addEventListener('click', () => { close(); resolve(false); });
    dialog.querySelector('[data-ok]').addEventListener('click', () => { close(); resolve(true); });
  });
}

export function formValues(form) {
  const data = {};
  new FormData(form).forEach((value, key) => {
    if (data[key] !== undefined) {
      if (!Array.isArray(data[key])) data[key] = [data[key]];
      data[key].push(value);
    } else {
      data[key] = value;
    }
  });
  return data;
}

export function fieldError(form, name, message) {
  const box = form.querySelector(`[data-error="${name}"]`);
  if (box) box.textContent = message || '';
}

export function clearErrors(form) {
  form.querySelectorAll('[data-error]').forEach((el) => { el.textContent = ''; });
}

export function debounce(fn, delay = 260) {
  let timer = null;
  return (...args) => {
    window.clearTimeout(timer);
    timer = window.setTimeout(() => fn(...args), delay);
  };
}

export function navigate(hash) {
  const target = hash.startsWith('#') ? hash : `#${hash}`;
  if (location.hash === target) {
    window.dispatchEvent(new HashChangeEvent('hashchange'));
  } else {
    location.hash = target;
  }
}

/* ------------------------------ 图标 ------------------------------ */

const ICONS = {
  search: '<circle cx="7" cy="7" r="5"/><path d="M11 11l4 4"/>',
  close: '<path d="M4 4l8 8M12 4l-8 8"/>',
  external: '<path d="M6 2H2v12h12V10"/><path d="M9 2h5v5"/><path d="M14 2L7 9"/>',
  user: '<circle cx="8" cy="6" r="3"/><path d="M3 14c0-2.6 2.2-4.5 5-4.5s5 1.9 5 4.5"/>',
  bell: '<path d="M8 2a4 4 0 0 0-4 4v3l-1.5 3h11L12 9V6a4 4 0 0 0-4-4z"/><path d="M6.5 14a1.5 1.5 0 0 0 3 0"/>',
  heart: '<path d="M8 13.5S2.5 10.4 2.5 6.6A3.1 3.1 0 0 1 8 4.6a3.1 3.1 0 0 1 5.5 2c0 3.8-5.5 6.9-5.5 6.9z"/>',
  flag: '<path d="M3.5 2v12"/><path d="M3.5 2.5h9l-2 3.5 2 3.5h-9"/>',
  edit: '<path d="M11.5 2.5l2 2L5 13H3v-2z"/>',
  trash: '<path d="M3 4h10M6 4V2.5h4V4M5 4l.6 9h4.8L11 4"/>',
  plus: '<path d="M8 3v10M3 8h10"/>',
  check: '<path d="M3 8.5l3.2 3L13 4.5"/>',
  logout: '<path d="M6 2H3v12h3"/><path d="M10 5l3 3-3 3"/><path d="M13 8H6"/>',
  arrowLeft: '<path d="M10 3L5 8l5 5"/>',
  chevronDown: '<path d="M3 6l5 5 5-5"/>',
};

export function icon(name, size = 16) {
  const body = ICONS[name] || '';
  return `<svg width="${size}" height="${size}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${body}</svg>`;
}
