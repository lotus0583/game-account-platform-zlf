/* 应用入口：顶栏、页脚、hash 路由与登录态守卫。 */

import { api, session, onSessionExpired } from './api.js';
import { escapeHtml, icon, navigate, roleText, toast } from './ui.js';

import { renderLogin } from './views/auth.js';
import { renderMarket } from './views/market.js';
import { renderAccount } from './views/account.js';
import { renderPublish } from './views/publish.js';
import { renderMe } from './views/me.js';
import { renderOrder } from './views/order.js';
import { renderAdmin } from './views/admin.js';

const ROUTES = [
  { pattern: /^\/login$/, view: renderLogin, title: '登录', public: true },
  { pattern: /^\/market$/, view: renderMarket, title: '市场', public: true },
  { pattern: /^\/account\/(\d+)$/, view: renderAccount, title: '账号档案', public: true },
  { pattern: /^\/publish$/, view: renderPublish, title: '挂牌账号' },
  { pattern: /^\/publish\/(\d+)$/, view: renderPublish, title: '编辑挂牌' },
  { pattern: /^\/me$/, view: renderMe, title: '我的' },
  { pattern: /^\/orders\/(\d+)$/, view: renderOrder, title: '订单详情' },
  { pattern: /^\/admin$/, view: renderAdmin, title: '管理台', admin: true },
];

function currentPath() {
  const raw = location.hash.replace(/^#/, '') || '/market';
  return raw.split('?')[0] || '/market';
}

function queryString() {
  const raw = location.hash.replace(/^#/, '');
  const index = raw.indexOf('?');
  return index >= 0 ? raw.slice(index + 1) : '';
}

function matchRoute(path) {
  for (const route of ROUTES) {
    const found = route.pattern.exec(path);
    if (found) return { route, params: found.slice(1) };
  }
  return null;
}

function navItem(href, label, path) {
  const active = (href === '#/market' && (path === '/market' || path.startsWith('/account/')))
    || (href === '#/me' && (path === '/me' || path.startsWith('/orders/')))
    || path === href.slice(1);
  return `<a href="${href}" ${active ? 'aria-current="page"' : ''}>${label}</a>`;
}

function renderShell() {
  const topbar = document.getElementById('topbar');
  const path = currentPath();
  const navParts = [
    navItem('#/market', '市场', path),
    navItem('#/publish', '挂牌账号', path),
    navItem('#/me', '我的', path),
  ];
  if (session.admin) navParts.push(navItem('#/admin', '管理台', path));

  const userArea = session.loggedIn
    ? `<a class="who" href="#/me">${escapeHtml(session.user.nickname || session.user.username)}
         <span class="role">${escapeHtml(roleText(session.user.role))}</span></a>
       <button type="button" class="btn btn-secondary btn-sm" data-logout>退出</button>`
    : '<a class="btn btn-secondary btn-sm" href="#/login">登录</a>';

  topbar.innerHTML = `<div class="topbar-inner">
    <a class="brand" href="#/market" aria-label="账号图录首页">
      <span class="brand-mark" aria-hidden="true">图</span>
      <span class="brand-name">账号图录</span>
      <span class="brand-sub">ZLF EXCHANGE</span>
    </a>
    <button type="button" class="nav-toggle" aria-label="打开菜单" aria-expanded="false" aria-controls="main-nav">${icon('chevronDown')}</button>
    <nav class="nav" id="main-nav" aria-label="主导航">${navParts.join('')}</nav>
    <div class="user-area">${userArea}</div>
  </div>`;

  const toggle = topbar.querySelector('.nav-toggle');
  const nav = topbar.querySelector('.nav');
  toggle.addEventListener('click', () => {
    const open = nav.classList.toggle('open');
    toggle.setAttribute('aria-expanded', String(open));
  });

  const logout = topbar.querySelector('[data-logout]');
  if (logout) {
    logout.addEventListener('click', async () => {
      try {
        await api.logout();
      } catch (err) {
        /* 无状态令牌，登出失败也照常清理本地会话 */
      }
      session.clear();
      toast('已退出登录', 'ok');
      navigate('#/market');
    });
  }
}

function renderFooter() {
  const footer = document.getElementById('footer');
  footer.innerHTML = `<div class="foot-inner">
    <span>账号图录 · 游戏账号交易平台（课程设计，全部交易为模拟）</span>
    <span class="foot-meta">zlf / WEFW-XYES</span>
  </div>`;
}

async function runRoute() {
  const path = currentPath();
  const matched = matchRoute(path);
  const root = document.getElementById('view');
  document.getElementById('main-nav')?.classList.remove('open');

  if (!matched) {
    document.title = '页面不存在 · 账号图录';
    root.innerHTML = `<div class="wrap"><div class="page-head"><h1>页面不存在</h1></div>
      <p class="muted" style="margin-bottom:18px">地址 <span class="mono">${escapeHtml(path)}</span> 没有对应的页面。</p>
      <a class="btn" href="#/market">回到市场</a></div>`;
    return;
  }

  const { route, params } = matched;
  if (route.admin && !session.admin) {
    if (!session.loggedIn) {
      navigate(`#/login?next=${encodeURIComponent(path)}`);
    } else {
      toast('管理台仅管理员可见', 'err');
      navigate('#/market');
    }
    return;
  }
  if (!route.public && !session.loggedIn) {
    navigate(`#/login?next=${encodeURIComponent(location.hash.replace(/^#/, '') || path)}`);
    return;
  }

  document.title = `${route.title} · 账号图录`;
  renderShell();
  root.innerHTML = '<div class="wrap"><div class="loading-rows"><div class="loading-row"></div><div class="loading-row"></div><div class="loading-row"></div></div></div>';
  try {
    await route.view({ root, params, query: new URLSearchParams(queryString()) });
  } catch (err) {
    root.innerHTML = `<div class="wrap"><div class="page-head"><h1>页面加载失败</h1></div>
      <div class="notice notice-accent">${escapeHtml(err && err.message ? err.message : '未知错误')}</div>
      <a class="btn btn-secondary" href="#/market">回到市场</a></div>`;
  }
  root.classList.remove('view-enter');
  void root.offsetWidth;
  root.classList.add('view-enter');
  window.scrollTo(0, 0);
}

onSessionExpired((message) => {
  toast(message || '登录已失效，请重新登录', 'err');
  renderShell();
  navigate(`#/login?next=${encodeURIComponent(currentPath())}`);
});

session.subscribe(() => renderShell());

window.addEventListener('hashchange', runRoute);
window.addEventListener('unhandledrejection', (event) => {
  const message = event.reason && event.reason.message ? event.reason.message : '操作失败';
  toast(message, 'err');
});

renderFooter();
renderShell();
if (!location.hash) {
  navigate('#/market');
} else {
  runRoute();
}
