/* 挂牌：发布与编辑账号 */

import { api, session } from '../api.js';
import {
  bindPlateImages, clearErrors, escapeHtml, fieldError, fmtMoney, formValues,
  linesToArray, navigate, plate, safeUrl, setLoading, stamps, toast, toNumber,
} from '../ui.js';

const PLATFORMS = ['安卓', 'iOS', 'PC', '全平台'];
const CONTACTS = [['WECHAT', '微信'], ['QQ', 'QQ'], ['PHONE', '手机号']];

function optionList(list, selected) {
  return list.map((item) => {
    const [value, label] = Array.isArray(item) ? item : [item, item];
    return `<option value="${escapeHtml(value)}" ${String(selected) === String(value) ? 'selected' : ''}>${escapeHtml(label)}</option>`;
  }).join('');
}

function errorLine(name) {
  return `<div class="field-error" data-error="${name}"></div>`;
}

export async function renderPublish({ root, params }) {
  const editId = params && params[0] ? Number(params[0]) : null;
  if (!session.loggedIn) {
    navigate(`#/login?next=${encodeURIComponent(editId ? `/publish/${editId}` : '/publish')}`);
    return;
  }

  let games = [];
  try {
    games = await api.games();
  } catch (err) {
    games = [];
  }
  if (!games.length) {
    root.innerHTML = `<div class="wrap"><div class="page-head"><h1>挂牌账号</h1></div>
      <div class="notice notice-accent">游戏列表读取失败，无法发布账号。</div>
      <a class="btn btn-secondary" href="#/market">回到市场</a></div>`;
    return;
  }

  let account = null;
  if (editId) {
    try {
      account = await api.account(editId);
    } catch (err) {
      root.innerHTML = `<div class="wrap"><div class="page-head"><h1>挂牌不存在</h1></div>
        <div class="notice notice-accent">${escapeHtml(err.message || '读取失败')}</div>
        <a class="btn btn-secondary" href="#/me">回到我的</a></div>`;
      return;
    }
    if (Number(account.sellerId) !== Number(session.user.id)) {
      root.innerHTML = `<div class="wrap"><div class="page-head"><h1>不能编辑这条挂牌</h1></div>
        <div class="notice notice-accent">这条账号不是你发布的。</div>
        <a class="btn btn-secondary" href="#/account/${account.id}">查看账号档案</a></div>`;
      return;
    }
    if (!['WAIT_AUDIT', 'OFFLINE'].includes(account.status)) {
      root.innerHTML = `<div class="wrap"><div class="page-head"><h1>当前状态不能修改</h1></div>
        <div class="notice notice-accent">只有待审核或已下架的账号可以编辑。当前状态：${escapeHtml(account.statusText || account.status)}。</div>
        <a class="btn btn-secondary" href="#/account/${account.id}">查看账号档案</a></div>`;
      return;
    }
  }

  const data = account || {
    gameId: games[0].id,
    platform: '安卓',
    tradeType: 'BOTH',
    contactType: 'WECHAT',
    images: [],
    tags: '',
  };
  const trade = data.tradeType || 'BOTH';
  const imageText = (data.images && data.images.length ? data.images : (data.coverImage ? [data.coverImage] : []))
    .filter(Boolean)
    .join('\n');

  root.innerHTML = `<div class="wrap">
    <div class="page-head">
      <div>
        <p class="eyebrow"><span>03</span> PUBLISH / ${editId ? '编辑挂牌' : '挂牌账号'}</p>
        <h1>${editId ? '编辑挂牌' : '挂牌账号'}</h1>
        <p class="sub">${editId ? '修改后需要重新审核，审核通过才会回到在售。' : '填写账号信息后提交审核。管理员通过后，账号出现在市场里。'}</p>
      </div>
      <div class="head-side">${account ? stamps.account(account.status) : '<span class="muted small">提交后进入待审核</span>'}</div>
    </div>

    <form id="publish-form" novalidate>
      <div class="form-grid">
        <section class="form-section span-2">
          <h2 class="block-title">账号归属</h2>
          <div class="form-grid">
            <div class="field">
              <label for="p-game">游戏 <span class="req">*</span></label>
              <select class="select" id="p-game" name="gameId" required>${optionList(games.map((game) => [game.id, `${game.name}（${game.categoryName || '未分类'}）`]), data.gameId)}</select>
              ${errorLine('gameId')}
            </div>
            <div class="field">
              <label for="p-platform">平台</label>
              <select class="select" id="p-platform" name="platform">${optionList(PLATFORMS, data.platform || '安卓')}</select>
            </div>
            <div class="field">
              <label for="p-server">大区 / 服务器</label>
              <input class="input" id="p-server" name="serverName" maxlength="50" placeholder="例如 安卓 QQ 区 201 区" value="${escapeHtml(data.serverName || '')}">
            </div>
            <div class="field">
              <label for="p-title">账号标题 <span class="req">*</span></label>
              <input class="input" id="p-title" name="title" maxlength="100" placeholder="例如 王者荣耀 V10 全英雄 208 皮肤" value="${escapeHtml(data.title || '')}">
              ${errorLine('title')}
            </div>
          </div>
        </section>

        <section class="form-section span-2">
          <h2 class="block-title">账号数据</h2>
          <div class="form-grid">
            <div class="field">
              <label for="p-level">账号等级</label>
              <input class="input" id="p-level" name="accountLevel" type="number" min="0" max="9999" inputmode="numeric" value="${escapeHtml(data.accountLevel || '')}">
            </div>
            <div class="field">
              <label for="p-rank">段位 / 战力</label>
              <input class="input" id="p-rank" name="rankTitle" maxlength="50" placeholder="例如 荣耀王者 50 星" value="${escapeHtml(data.rankTitle || '')}">
            </div>
            <div class="field">
              <label for="p-hero">英雄 / 角色数</label>
              <input class="input" id="p-hero" name="heroCount" type="number" min="0" inputmode="numeric" value="${escapeHtml(data.heroCount || '')}">
              ${errorLine('heroCount')}
            </div>
            <div class="field">
              <label for="p-skin">皮肤数</label>
              <input class="input" id="p-skin" name="skinCount" type="number" min="0" inputmode="numeric" value="${escapeHtml(data.skinCount || '')}">
              ${errorLine('skinCount')}
            </div>
          </div>
        </section>

        <section class="form-section span-2">
          <h2 class="block-title">描述与图片</h2>
          <div class="field">
            <label for="p-desc">账号描述</label>
            <textarea class="textarea" id="p-desc" name="description" placeholder="写清楚账号的实际情况，例如皮肤、实名、能否换绑。">${escapeHtml(data.description || '')}</textarea>
          </div>
          <div class="form-grid">
            <div class="field">
              <label for="p-tags">标签</label>
              <input class="input" id="p-tags" name="tags" maxlength="200" placeholder="用逗号分隔，例如 V10,全英雄,限定皮肤" value="${escapeHtml(data.tags || '')}">
            </div>
            <div class="field">
              <label for="p-images">图片地址</label>
              <textarea class="textarea" id="p-images" name="images" style="min-height:96px" placeholder="每行一个 http(s) 地址，可为空。本项目不提供图片上传，只保存图片地址。">${escapeHtml(imageText)}</textarea>
            </div>
          </div>
        </section>

        <section class="form-section span-2">
          <h2 class="block-title">交易与价格</h2>
          <div class="form-grid">
            <div class="field">
              <label for="p-trade">交易方式 <span class="req">*</span></label>
              <select class="select" id="p-trade" name="tradeType">
                <option value="SALE" ${trade === 'SALE' ? 'selected' : ''}>出售</option>
                <option value="RENT" ${trade === 'RENT' ? 'selected' : ''}>出租</option>
                <option value="BOTH" ${trade === 'BOTH' ? 'selected' : ''}>出售或出租</option>
              </select>
            </div>
            <div class="field" data-price="sale">
              <label for="p-saleprice">出售价（元） <span class="req">*</span></label>
              <input class="input" id="p-saleprice" name="salePrice" type="number" min="0" step="0.01" inputmode="decimal" value="${escapeHtml(data.salePrice || '')}">
              ${errorLine('salePrice')}
            </div>
            <div class="field" data-price="rent">
              <label for="p-rentprice">日租价（元 / 天） <span class="req">*</span></label>
              <input class="input" id="p-rentprice" name="rentPrice" type="number" min="0" step="0.01" inputmode="decimal" value="${escapeHtml(data.rentPrice || '')}">
              ${errorLine('rentPrice')}
            </div>
            <div class="field" data-price="rent">
              <label for="p-deposit">押金（元）</label>
              <input class="input" id="p-deposit" name="deposit" type="number" min="0" step="0.01" inputmode="decimal" value="${escapeHtml(data.deposit || '')}">
              ${errorLine('deposit')}
            </div>
          </div>
          <p class="hint">出售需要填写出售价；出租需要填写日租价，押金可为空；两者都做请选“出售或出租”。金额由服务端复核。</p>
        </section>

        <section class="form-section span-2">
          <h2 class="block-title">联系与外部链接</h2>
          <div class="form-grid">
            <div class="field">
              <label for="p-contacttype">联系方式</label>
              <select class="select" id="p-contacttype" name="contactType">${optionList(CONTACTS, data.contactType || 'WECHAT')}</select>
            </div>
            <div class="field">
              <label for="p-contactvalue">联系方式内容</label>
              <input class="input" id="p-contactvalue" name="contactValue" maxlength="100" placeholder="例如微信号、QQ 号或手机号" value="${escapeHtml(data.contactValue || '')}">
            </div>
            <div class="field span-2">
              <label for="p-external">外部展示链接</label>
              <input class="input" id="p-external" name="externalLink" maxlength="500" placeholder="选填，http:// 或 https:// 开头，例如 5173、闲鱼的账号展示页" value="${escapeHtml(data.externalLink || '')}">
              ${errorLine('externalLink')}
            </div>
          </div>
          <p class="hint">外部链接只做展示，平台不托管账号，也不对链接内容负责。</p>
        </section>

        <div class="span-2 btn-row" style="border-top:1px solid var(--line);padding-top:16px">
          <button class="btn" type="submit" data-submit>${editId ? '保存修改' : '提交审核'}</button>
          <a class="btn btn-secondary" href="${editId ? `#/account/${editId}` : '#/market'}">取消</a>
          <span class="muted small">${editId ? '修改后状态回到待审核。' : '提交后状态为待审核，管理员通过后进入在售。'}</span>
        </div>
      </div>
    </form>
  </div>`;

  bindPlateImages(root);
  const form = root.querySelector('#publish-form');

  function syncPriceFields() {
    const tradeValue = form.querySelector('#p-trade').value;
    form.querySelectorAll('[data-price="sale"]').forEach((el) => { el.hidden = tradeValue === 'RENT'; });
    form.querySelectorAll('[data-price="rent"]').forEach((el) => { el.hidden = tradeValue === 'SALE'; });
  }
  form.querySelector('#p-trade').addEventListener('change', syncPriceFields);
  syncPriceFields();

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    clearErrors(form);
    const raw = formValues(form);
    const tradeValue = raw.tradeType || 'BOTH';
    let valid = true;

    const title = String(raw.title || '').trim();
    if (!title) { fieldError(form, 'title', '请填写账号标题'); valid = false; }
    if (title.length > 100) { fieldError(form, 'title', '标题不能超过 100 个字符'); valid = false; }

    const salePrice = toNumber(raw.salePrice) || 0;
    const rentPrice = toNumber(raw.rentPrice) || 0;
    const deposit = toNumber(raw.deposit) || 0;
    if (tradeValue !== 'RENT' && salePrice <= 0) { fieldError(form, 'salePrice', '出售价需要大于 0'); valid = false; }
    if (tradeValue !== 'SALE' && rentPrice <= 0) { fieldError(form, 'rentPrice', '日租价需要大于 0'); valid = false; }
    if (deposit < 0) { fieldError(form, 'deposit', '押金不能为负数'); valid = false; }

    const external = String(raw.externalLink || '').trim();
    if (external && !/^https?:\/\//i.test(external)) { fieldError(form, 'externalLink', '外部链接需以 http:// 或 https:// 开头'); valid = false; }

    const images = linesToArray(raw.images);
    const badImage = images.find((url) => !safeUrl(url));
    if (badImage) {
      toast(`图片地址需以 http:// 或 https:// 开头：${badImage}`, 'err');
      valid = false;
    }

    if (!valid) return;

    const payload = {
      gameId: Number(raw.gameId),
      serverName: String(raw.serverName || '').trim() || null,
      platform: raw.platform || null,
      title,
      description: String(raw.description || '').trim() || null,
      accountLevel: toNumber(raw.accountLevel),
      rankTitle: String(raw.rankTitle || '').trim() || null,
      heroCount: toNumber(raw.heroCount),
      skinCount: toNumber(raw.skinCount),
      salePrice: tradeValue === 'RENT' ? 0 : salePrice,
      rentPrice: tradeValue === 'SALE' ? 0 : rentPrice,
      deposit: tradeValue === 'SALE' ? 0 : deposit,
      tradeType: tradeValue,
      externalLink: external || null,
      contactType: raw.contactType || null,
      contactValue: String(raw.contactValue || '').trim() || null,
      images,
      tags: String(raw.tags || '').trim() || null,
    };

    const submit = form.querySelector('[data-submit]');
    submit.disabled = true;
    setLoading(true);
    try {
      const result = editId
        ? await api.updateAccount(editId, payload)
        : await api.createAccount(payload);
      toast(editId ? '已保存，等待重新审核' : '已提交，等待管理员审核', 'ok');
      navigate(`#/account/${result.id}`);
    } catch (err) {
      const message = err.message || '提交失败';
      if (/价格|押金/.test(message)) fieldError(form, 'salePrice', message);
      else if (/链接/.test(message)) fieldError(form, 'externalLink', message);
      else if (/标题|名称/.test(message)) fieldError(form, 'title', message);
      else toast(message, 'err');
    } finally {
      setLoading(false);
      submit.disabled = false;
    }
  });
}
