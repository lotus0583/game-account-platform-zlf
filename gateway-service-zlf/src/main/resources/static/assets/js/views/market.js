/* 市场：在售账号列表与筛选 */

import { api } from '../api.js';
import {
  bindPlateImages, emptyState, escapeHtml, fmtMoney, pagination,
  plate, setLoading, toast, tradeTypeText,
} from '../ui.js';
import { mountDotLoader, mountTradeFlow } from '../leibox.js';

const state = {
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  gameId: '',
  categoryId: '',
  tradeType: '',
  platform: '',
  minPrice: '',
  maxPrice: '',
  sortBy: 'latest',
};

let categories = [];
let games = [];
let lastQuery = null;

function priceCell(account) {
  const sale = Number(account.salePrice) > 0 ? Number(account.salePrice) : 0;
  const rent = Number(account.rentPrice) > 0 ? Number(account.rentPrice) : 0;
  const deposit = Number(account.deposit) > 0 ? Number(account.deposit) : 0;
  if (sale) {
    return {
      main: `¥${fmtMoney(sale)}`,
      sub: rent ? `可租 ¥${fmtMoney(rent)} / 天` : '',
    };
  }
  if (rent) {
    return {
      main: `¥${fmtMoney(rent)}<small> / 天</small>`,
      sub: deposit ? `押金 ¥${fmtMoney(deposit)}` : '',
    };
  }
  return { main: '面议', sub: '' };
}

function row(account) {
  const price = priceCell(account);
  const href = `#/account/${account.id}`;
  const spec = [
    account.accountLevel ? `Lv.${account.accountLevel}` : '等级未填',
    account.rankTitle || '段位未填',
    account.skinCount ? `${account.skinCount} 皮肤` : '',
  ].filter(Boolean);
  return `<article class="account-row">
    <a href="${href}" class="plate-link" aria-label="查看账号：${escapeHtml(account.title)}">${plate(account)}</a>
    <div class="row-main">
      <a class="row-title" href="${href}">${escapeHtml(account.title)}</a>
      <p class="row-meta">${escapeHtml(account.gameName || '未标注游戏')} · ${escapeHtml(account.serverName || '未填大区')} · ${escapeHtml(account.platform || '未填平台')} · ${escapeHtml(tradeTypeText(account.tradeType))}</p>
    </div>
    <div class="row-spec">${spec.map((item) => `<span>${escapeHtml(item)}</span>`).join('')}</div>
    <div class="row-price">
      <span class="p-main">${price.main}</span>
      ${price.sub ? `<span class="p-sub">${escapeHtml(price.sub)}</span>` : ''}
    </div>
    <div class="row-action"><a class="btn btn-secondary btn-sm" href="${href}">查看</a></div>
  </article>`;
}

function gameOptions() {
  const list = state.categoryId
    ? games.filter((game) => String(game.categoryId) === String(state.categoryId))
    : games;
  return '<option value="">全部游戏</option>' + list
    .map((game) => `<option value="${game.id}" ${String(state.gameId) === String(game.id) ? 'selected' : ''}>${escapeHtml(game.name)}</option>`)
    .join('');
}

export async function renderMarket({ root }) {
  root.innerHTML = `<div class="wrap">
    <section class="market-hero">
      <div class="hero-copy">
        <p class="eyebrow"><span>01</span> MARKET / 在售市场</p>
        <h1>在售账号<span class="hero-dot">.</span></h1>
        <p class="sub">每条挂牌均经管理员审核；价格由卖家填写，订单金额由服务端计算。</p>
        <ul class="hero-tags" aria-label="平台规则">
          <li>人工审核</li><li>一账号一单</li><li>模拟支付</li><li>全程留痕</li>
        </ul>
      </div>
      <div class="hero-side">
        <span class="hero-count" id="market-count">读取中</span>
        <span class="hero-side-label">ON SALE / 当前在售</span>
      </div>
    </section>
    <div class="market-layout">
      <aside class="filter-rail" aria-label="筛选条件">
        <div class="rail-head"><span>筛选条件</span><span class="mono">FILTER</span></div>
        <button type="button" class="filter-toggle btn btn-secondary btn-sm" aria-expanded="false" aria-controls="filter-form">筛选条件</button>
        <form id="filter-form">
          <div class="filter-groups">
            <div class="filter-group">
              <label class="field-label" for="f-keyword">关键词</label>
              <input class="input" id="f-keyword" name="keyword" placeholder="账号标题，例如 王者" value="${escapeHtml(state.keyword)}">
            </div>
            <div class="filter-group">
              <label class="field-label" for="f-game">游戏</label>
              <select class="select" id="f-game" name="gameId">${gameOptions()}</select>
            </div>
            <div class="filter-group">
              <label class="field-label" for="f-category">分类</label>
              <select class="select" id="f-category" name="categoryId">
                <option value="">全部分类</option>
                ${categories.map((item) => `<option value="${item.id}" ${String(state.categoryId) === String(item.id) ? 'selected' : ''}>${escapeHtml(item.name)}</option>`).join('')}
              </select>
            </div>
            <div class="filter-group">
              <label class="field-label" for="f-trade">交易方式</label>
              <select class="select" id="f-trade" name="tradeType">
                <option value="">全部</option>
                <option value="SALE" ${state.tradeType === 'SALE' ? 'selected' : ''}>出售</option>
                <option value="RENT" ${state.tradeType === 'RENT' ? 'selected' : ''}>出租</option>
                <option value="BOTH" ${state.tradeType === 'BOTH' ? 'selected' : ''}>出售或出租</option>
              </select>
            </div>
            <div class="filter-group">
              <label class="field-label" for="f-platform">平台</label>
              <select class="select" id="f-platform" name="platform">
                <option value="">全部平台</option>
                ${['安卓', 'iOS', 'PC', '全平台'].map((item) => `<option value="${item}" ${state.platform === item ? 'selected' : ''}>${item}</option>`).join('')}
              </select>
            </div>
            <div class="filter-group">
              <span class="field-label">出售价格区间</span>
              <div class="filter-grid">
                <input class="input" name="minPrice" inputmode="decimal" placeholder="最低" aria-label="最低价格" value="${escapeHtml(state.minPrice)}">
                <input class="input" name="maxPrice" inputmode="decimal" placeholder="最高" aria-label="最高价格" value="${escapeHtml(state.maxPrice)}">
              </div>
            </div>
          </div>
          <div class="filter-actions">
            <button class="btn btn-sm" type="submit">应用筛选</button>
            <button class="btn btn-secondary btn-sm" type="button" data-reset>清空</button>
          </div>
        </form>
      </aside>

      <div class="market-main">
        <div class="result-head">
          <span id="result-count">读取中</span>
          <label class="sort" for="sort-select">排序
            <select class="select" id="sort-select">
              <option value="latest" ${state.sortBy === 'latest' ? 'selected' : ''}>最新挂牌</option>
              <option value="priceAsc" ${state.sortBy === 'priceAsc' ? 'selected' : ''}>价格从低到高</option>
              <option value="priceDesc" ${state.sortBy === 'priceDesc' ? 'selected' : ''}>价格从高到低</option>
              <option value="hot" ${state.sortBy === 'hot' ? 'selected' : ''}>热度</option>
            </select>
          </label>
        </div>
        <div class="list-cols" aria-hidden="true">
          <span>图版</span><span>账号</span><span>账号数据</span><span style="text-align:right">价格</span><span></span>
        </div>
        <div id="account-list" aria-live="polite"><div class="loader-panel" id="market-list-loader"></div></div>
        <div id="market-pagination"></div>

        <section class="flow-band" aria-labelledby="flow-title">
          <div class="flow-head">
            <p class="eyebrow"><span>02</span> HOW IT WORKS</p>
            <p class="flow-lead">从挂牌到评价，每一步都有状态与日志。悬停或聚焦流程行，展开该步骤的机制标签。</p>
          </div>
          <div id="market-flow"></div>
        </section>

        <div class="market-side">
          <div class="side-block">
            <p class="eyebrow"><span>03</span> TRENDING</p>
            <h2 class="block-title">热度靠前</h2>
            <ol class="side-list" id="hot-list"><li class="muted small">读取中</li></ol>
          </div>
        </div>
      </div>
    </div>
  </div>`;

  const list = root.querySelector('#account-list');
  const pager = root.querySelector('#market-pagination');
  const countEl = root.querySelector('#result-count');
  const totalEl = root.querySelector('#market-count');
  const form = root.querySelector('#filter-form');
  const filterRail = root.querySelector('.filter-rail');
  const filterToggle = root.querySelector('.filter-toggle');
  const flowHost = root.querySelector('#market-flow');
  if (flowHost) mountTradeFlow(flowHost);
  let listLoader = null;
  filterToggle.addEventListener('click', () => {
    const open = filterRail.classList.toggle('open');
    filterToggle.setAttribute('aria-expanded', String(open));
  });

  try {
    [categories, games] = await Promise.all([api.categories(), api.games()]);
  } catch (err) {
    categories = [];
    games = [];
  }

  async function loadHot() {
    const box = root.querySelector('#hot-list');
    try {
      const hot = await api.hotAccounts(5);
      if (!hot || !hot.length) {
        box.innerHTML = '<li class="muted small">暂无数据</li>';
        return;
      }
      box.innerHTML = hot.map((item, index) => `<li>
        <span class="idx">${String(index + 1).padStart(2, '0')}</span>
        <a class="t" href="#/account/${item.id}">${escapeHtml(item.title)}</a>
        <span class="p">¥${fmtMoney(item.salePrice || item.rentPrice)}</span>
      </li>`).join('');
    } catch (err) {
      box.innerHTML = '<li class="muted small">热门数据读取失败</li>';
    }
  }

  async function load() {
    lastQuery = { ...state };
    setLoading(true);
    if (listLoader) {
      try { listLoader.destroy(); } catch (err) { /* ignore */ }
      listLoader = null;
    }
    list.innerHTML = '<div class="loader-panel" id="market-list-loader"></div>';
    listLoader = mountDotLoader(root.querySelector('#market-list-loader'), '正在检索在售账号');
    pager.innerHTML = '';
    const startedAt = performance.now();
    try {
      const page = await api.accounts({
        pageNum: lastQuery.pageNum,
        pageSize: lastQuery.pageSize,
        keyword: lastQuery.keyword,
        gameId: lastQuery.gameId,
        categoryId: lastQuery.categoryId,
        tradeType: lastQuery.tradeType,
        platform: lastQuery.platform,
        minPrice: lastQuery.minPrice,
        maxPrice: lastQuery.maxPrice,
        status: 'ON_SALE',
        sortBy: lastQuery.sortBy,
      });
      // 本地接口很快；给点阵加载一个最短可见窗口（约 380ms），避免一闪而过。
      const elapsed = performance.now() - startedAt;
      if (elapsed < 380) await new Promise((resolve) => window.setTimeout(resolve, 380 - elapsed));
      if (listLoader) {
        try { listLoader.destroy(); } catch (err) { /* ignore */ }
        listLoader = null;
      }
      const items = (page && page.list) || [];
      countEl.textContent = `共 ${page ? page.total : 0} 条`;
      totalEl.innerHTML = `${page ? page.total : 0}<small>条在售</small>`;
      if (!items.length) {
        list.innerHTML = emptyState('没有匹配的账号', '换一个关键词，或放宽价格与平台条件。', '<div style="margin-top:14px"><button type="button" class="btn btn-secondary btn-sm" data-reset>清空筛选</button></div>');
      } else {
        list.innerHTML = items.map(row).join('');
        bindPlateImages(list);
      }
      pager.innerHTML = pagination(page);
      pager.querySelectorAll('[data-page]').forEach((button) => {
        button.addEventListener('click', () => {
          const target = Number(button.dataset.page);
          if (!Number.isFinite(target) || target < 1) return;
          state.pageNum = target;
          load();
        });
      });
      root.querySelectorAll('[data-reset]').forEach((button) => {
        if (button.dataset.bound) return;
        button.dataset.bound = '1';
        button.addEventListener('click', reset);
      });
    } catch (err) {
      if (listLoader) {
        try { listLoader.destroy(); } catch (e) { /* ignore */ }
        listLoader = null;
      }
      list.innerHTML = `<div class="notice notice-accent">${escapeHtml(err.message || '读取账号列表失败')}</div>`;
      countEl.textContent = '读取失败';
      totalEl.textContent = '';
    } finally {
      if (listLoader) {
        try { listLoader.destroy(); } catch (err) { /* ignore */ }
        listLoader = null;
      }
      setLoading(false);
    }
  }

  function readForm() {
    const data = new URLSearchParams(new FormData(form));
    state.keyword = (data.get('keyword') || '').trim();
    state.gameId = data.get('gameId') || '';
    state.categoryId = data.get('categoryId') || '';
    state.tradeType = data.get('tradeType') || '';
    state.platform = data.get('platform') || '';
    state.minPrice = (data.get('minPrice') || '').trim();
    state.maxPrice = (data.get('maxPrice') || '').trim();
    state.pageNum = 1;
  }

  function reset() {
    Object.assign(state, {
      pageNum: 1, keyword: '', gameId: '', categoryId: '', tradeType: '',
      platform: '', minPrice: '', maxPrice: '', sortBy: 'latest',
    });
    form.querySelector('[name="keyword"]').value = '';
    form.querySelector('[name="gameId"]').value = '';
    form.querySelector('[name="categoryId"]').value = '';
    form.querySelector('[name="tradeType"]').value = '';
    form.querySelector('[name="platform"]').value = '';
    form.querySelector('[name="minPrice"]').value = '';
    form.querySelector('[name="maxPrice"]').value = '';
    root.querySelector('#sort-select').value = 'latest';
    load();
  }

  form.addEventListener('submit', (event) => {
    event.preventDefault();
    readForm();
    const min = Number(state.minPrice);
    const max = Number(state.maxPrice);
    if (state.minPrice && state.maxPrice && Number.isFinite(min) && Number.isFinite(max) && min > max) {
      toast('最低价格不能高于最高价格', 'err');
      return;
    }
    load();
  });

  root.querySelector('#f-category').addEventListener('change', () => {
    state.categoryId = root.querySelector('#f-category').value;
    state.gameId = '';
    root.querySelector('#f-game').innerHTML = gameOptions();
  });

  root.querySelector('#sort-select').addEventListener('change', (event) => {
    state.sortBy = event.target.value;
    state.pageNum = 1;
    load();
  });

  loadHot();
  await load();
}
