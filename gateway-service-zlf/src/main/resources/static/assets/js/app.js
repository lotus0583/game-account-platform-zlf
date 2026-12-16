/* 应用入口：顶栏、页脚、hash 路由与登录态守卫。 */

import { api, session, onSessionExpired } from './api.js';
import { escapeHtml, icon, navigate, roleText, toast } from './ui.js';
import { disposeTransient, mountDotLoader, mountQuickDock } from './leibox.js';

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

/* 顶栏导航：编号 + 名称，MONO 版把编号当作可读的版面标记。 */
function navItem(href, label, path, no) {
  const active = (href === '#/market' && (path === '/market' || path.startsWith('/account/')))
    || (href === '#/me' && (path === '/me' || path.startsWith('/orders/')))
    || path === href.slice(1);
  return `<a href="${href}" ${active ? 'aria-current="page"' : ''}><span class="nav-no">${no}</span><span>${label}</span></a>`;
}

/* 快捷入口（LeiBox soft-action-wheel）只在逛市场 / 看档案时出现。 */
function syncDock(path) {
  const dock = document.getElementById('quick-dock');
  if (!dock) return;
  dock.hidden = !(path === '/market' || path.startsWith('/account/'));
}

function renderShell() {
  const topbar = document.getElementById('topbar');
  const path = currentPath();
  const navParts = [
    navItem('#/market', '市场', path, '01'),
    navItem('#/publish', '挂牌账号', path, '02'),
    navItem('#/me', '我的', path, '03'),
  ];
  if (session.admin) navParts.push(navItem('#/admin', '管理台', path, '04'));

  const userArea = session.loggedIn
    ? `<a class="who" href="#/me" title="进入我的"><span class="who-name">${escapeHtml(session.user.nickname || session.user.username)}</span>
         <span class="role">${escapeHtml(roleText(session.user.role))}</span></a>
       <button type="button" class="btn btn-secondary btn-sm" data-logout>退出</button>`
    : '<a class="btn btn-secondary btn-sm" href="#/login">登录</a>';

  topbar.innerHTML = `<div class="topbar-inner">
    <a class="brand" href="#/market" aria-label="账号图录首页">
      <span class="brand-mark" aria-hidden="true">图</span>
      <span class="brand-text"><span class="brand-name">账号图录</span><span class="brand-sub">ZLF EXCHANGE · MONO</span></span>
    </a>
    <nav class="nav" id="main-nav" aria-label="主导航">${navParts.join('')}</nav>
    <div class="user-area">${userArea}</div>
    <button type="button" class="nav-toggle" aria-label="打开菜单" aria-expanded="false" aria-controls="main-nav">${icon('chevronDown')}</button>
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
  syncDock(path);
}

function renderFooter() {
  const footer = document.getElementById('footer');
  footer.innerHTML = `<div class="foot-inner">
    <div class="foot-top">
      <div class="foot-brand">
        <span class="foot-mark" aria-hidden="true">图</span>
        <div>
          <div class="foot-name">账号图录</div>
          <div class="foot-sub">GAME ACCOUNT EXCHANGE / MONO EDITION</div>
        </div>
      </div>
      <div class="foot-cols">
        <div><span class="foot-k">MARKET</span><a href="#/market">在售账号</a><a href="#/publish">挂牌账号</a></div>
        <div><span class="foot-k">ACCOUNT</span><a href="#/me">我的</a><a href="#/me?tab=orders">我的订单</a></div>
        <div><span class="foot-k">ABOUT</span><span>课程设计 · 全部交易为模拟</span><span>zlf / WEFW-XYES</span></div>
      </div>
    </div>
    <div class="foot-bar"><span>© 2026 账号图录 ZLF</span><span>MONO EDITION / 黑白版</span><span>DESIGNED FOR THE RECORD</span></div>
  </div>`;
}

function routeLoaderHtml() {
  return `<div class="wrap"><div class="route-loading"><div class="loader-panel" id="route-loader"></div><p class="route-loading-text">LOADING / 正在读取页面</p></div></div>`;
}

async function runRoute() {
  const path = currentPath();
  const matched = matchRoute(path);
  const root = document.getElementById('view');
  document.getElementById('main-nav')?.classList.remove('open');
  disposeTransient();
  syncDock(path);

  if (!matched) {
    document.title = '页面不存在 · 账号图录';
    root.innerHTML = `<div class="wrap"><div class="page-head"><p class="eyebrow"><span>404</span> NOT FOUND</p><h1>页面不存在</h1></div>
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
  root.innerHTML = routeLoaderHtml();
  let loader = null;
  try {
    loader = mountDotLoader(root.querySelector('#route-loader'), '正在读取页面');
    await route.view({ root, params, query: new URLSearchParams(queryString()) });
  } catch (err) {
    root.innerHTML = `<div class="wrap"><div class="page-head"><p class="eyebrow"><span>ERROR</span> LOAD FAILED</p><h1>页面加载失败</h1></div>
      <div class="notice notice-accent">${escapeHtml(err && err.message ? err.message : '未知错误')}</div>
      <a class="btn btn-secondary" href="#/market">回到市场</a></div>`;
  } finally {
    if (loader) {
      try { loader.destroy(); } catch (err) { /* ignore */ }
      loader = null;
    }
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
const dockHost = document.getElementById('quick-dock');
if (dockHost) mountQuickDock(dockHost);
renderShell();
if (!location.hash) {
  navigate('#/market');
} else {
  runRoute();
}
