/*
 * LeiBox 接入层 —— 账号图录 · MONO 黑白版
 * 组件来源：LeiBox（https://leibox.pantoria.cn）vanilla 原生 DOM 包；来源与许可见
 * assets/js/vendor/leibox/NOTICE.md。本文件只负责把组件挂到页面、统一黑白色调，并把
 * 交互接到本项目真实路由 / 数据上；未修改组件核心动效算法。
 *
 * 选用的三个组件与落点：
 *   1) ai-generating（点阵加载）      → 市场列表、账号档案、路由切换的 loading 态
 *   2) stacked-metadata（标签叠放展开）→ 市场页「交易流程 / HOW IT WORKS」步骤带
 *   3) soft-action-wheel（柔光环形菜单）→ 市场 / 账号档案页右下角「快捷入口」浮动菜单
 */
import { mountAiImageGeneration } from './vendor/leibox/ai-generating/AiImageGenerationEngine.js';
import { mountStackedMetadata } from './vendor/leibox/stacked-metadata/StackedMetadataEngine.js';
import { mountSoftActionWheel } from './vendor/leibox/soft-action-wheel/SoftActionWheelEngine.js';

const transient = new Set();

/** 销毁随路由切换而消失的临时组件（加载点阵、交易流程）。快捷入口常驻，不在此列。 */
export function disposeTransient() {
  transient.forEach((ctrl) => {
    try { ctrl.destroy(); } catch (err) { /* ignore */ }
  });
  transient.clear();
}

function addShadowStyle(ctrl, css) {
  try {
    const style = document.createElement('style');
    style.textContent = css;
    ctrl.root.appendChild(style);
  } catch (err) { /* ignore */ }
}

/* --------------------------------------------------------------------------
 * 1) 点阵加载 —— ai-generating
 * 原组件用于「图片生成中」的 20×20 点阵呼吸；这里把标题换成业务文案，并将卡片
 * 收紧为 240px 黑白方阵，作为列表 / 详情的加载反馈（保留原双焦点动效算法）。
 * -------------------------------------------------------------------------- */
export function mountDotLoader(host, label = '正在读取数据') {
  if (!host) return { destroy() {} };
  host.innerHTML = '';
  const ctrl = mountAiImageGeneration(host);
  const root = ctrl.root;
  const title = root.querySelector('.title');
  if (title) title.textContent = label;
  addShadowStyle(ctrl, `
    .motion-body { min-height: 0 !important; display: flex !important; align-items: center; justify-content: center; }
    .container { gap: 8px !important; align-items: center !important; }
    .title { font-family: "Cascadia Mono", Consolas, "Microsoft YaHei", monospace !important; font-size: 11px !important; letter-spacing: .12em !important; color: #55554f !important; padding-left: 0 !important; text-transform: uppercase; }
    .title::after { background-color: #0a0a0a !important; }
    .card { width: 240px !important; height: 240px !important; border-radius: 0 !important; background: #f0f0eb !important; border: 1px solid #d7d7cf !important; box-shadow: none !important; }
    .grid { transform: scale(0.56) !important; transform-origin: center center !important; }
  `);
  ctrl.update({ height: 320 });
  transient.add(ctrl);
  return ctrl;
}

/* --------------------------------------------------------------------------
 * 2) 交易流程 —— stacked-metadata
 * 原组件为「任务元数据标签叠放展开」；这里换成平台五步交易流程：
 * 标题为步骤名，三枚标签分别是「关键机制 / 步骤序号 / 参与方」，悬停或聚焦展开。
 * -------------------------------------------------------------------------- */
const FLOW_ITEMS = [
  { title: '卖家挂牌', priority: '资料审核', date: '第 1 步', assignee: '卖家' },
  { title: '管理员审核', priority: '通过才上架', date: '第 2 步', assignee: '管理员' },
  { title: '买家下单锁定', priority: '一账号一单', date: '第 3 步', assignee: '买家' },
  { title: '支付与确认', priority: '模拟支付', date: '第 4 步', assignee: '买卖双方' },
  { title: '评价与信用', priority: '信用分 +2', date: '第 5 步', assignee: '买家' },
];

export function mountTradeFlow(host) {
  if (!host) return { destroy() {} };
  host.innerHTML = '';
  const compact = window.matchMedia('(max-width: 760px)').matches;
  const ctrl = mountStackedMetadata(host, {
    heading: '一笔交易，五步留痕 · HOW IT WORKS',
    theme: 'light',
    expanded: -1,
    height: compact ? 384 : 444,
    items: FLOW_ITEMS,
  });
  addShadowStyle(ctrl, `
    .sm-scene { --sm-bg: #ffffff; --sm-fg: #0a0a0a; --sm-muted: #6e6e67; --sm-tag: #f0f0eb; --sm-ring: #0a0a0a; background: #ffffff !important; min-height: 0 !important; font-family: "Inter", "Segoe UI", "Microsoft YaHei", "PingFang SC", sans-serif !important; overflow: visible !important; }
    .sm-scene[data-theme=light] { --sm-bg: #ffffff; --sm-fg: #0a0a0a; --sm-muted: #6e6e67; --sm-tag: #f0f0eb; --sm-ring: #0a0a0a; }
    .sm-scene { place-items: center start !important; padding: 6px 4px 10px 8px; min-width: 0 !important; }
    .sm-list { width: 100% !important; max-width: 780px !important; transform: none; }
    .sm-heading { height: 28px; color: #0a0a0a !important; font-size: 18px !important; font-weight: 700 !important; letter-spacing: -.01em !important; margin: 0 0 8px 2px !important; gap: 10px !important; }
    .sm-heading svg { display: none !important; }
    .sm-row { height: 76px !important; --sm-overlap: 12px !important; --sm-gap: 6px !important; }
    .sm-row:focus-visible { outline: 2px solid #0a0a0a !important; outline-offset: 2px !important; border-radius: 0 !important; }
    .sm-title { font-size: 22px !important; font-weight: 700 !important; letter-spacing: -.02em !important; left: 42px !important; }
    .sm-tag { height: 36px !important; top: 20px !important; padding: 0 12px !important; gap: 5px !important; font-size: 14px !important; line-height: 20px !important; letter-spacing: 0 !important; box-shadow: 0 0 0 4px #ffffff !important; background: #f0f0eb !important; color: #0a0a0a !important; border-radius: 999px !important; }
    .sm-tag svg { width: 15px !important; height: 15px !important; }
    .sm-row:before { background: #0a0a0a !important; }
    .sm-progress { background: conic-gradient(from 10deg, #0a0a0a 0 72deg, transparent 72deg 84deg, #0a0a0a 84deg 166deg, transparent 166deg 178deg, #0a0a0a 178deg 244deg, transparent 244deg 256deg, #c9c9c2 256deg 340deg, transparent 340deg) !important; }
    .sm-row:nth-child(2) .sm-progress { background: conic-gradient(from 10deg, #0a0a0a 0 72deg, transparent 72deg 84deg, #0a0a0a 84deg 166deg, transparent 166deg 178deg, #0a0a0a 178deg 256deg, transparent 256deg 268deg, #0a0a0a 268deg 340deg, transparent 340deg) !important; }
    .sm-row:nth-child(3) .sm-progress { background: conic-gradient(from 10deg, #0a0a0a 0 72deg, transparent 72deg 84deg, #0a0a0a 84deg 166deg, transparent 166deg 178deg, #0a0a0a 178deg 256deg, transparent 256deg 268deg, #c9c9c2 268deg 340deg, transparent 340deg) !important; }
    .sm-row:nth-child(4) .sm-progress { background: conic-gradient(from 10deg, #0a0a0a 0 72deg, transparent 72deg 84deg, #0a0a0a 84deg 166deg, transparent 166deg 178deg, #c9c9c2 178deg 256deg, transparent 256deg 268deg, #c9c9c2 268deg 340deg, transparent 340deg) !important; }
    .sm-row:nth-child(5) .sm-progress { background: conic-gradient(from 10deg, #0a0a0a 0 72deg, transparent 72deg 84deg, #c9c9c2 84deg 166deg, transparent 166deg 178deg, #c9c9c2 178deg 256deg, transparent 256deg 268deg, #c9c9c2 268deg 340deg, transparent 340deg) !important; }
    @container (max-width: 600px) {
      .sm-heading { font-size: 17px !important; height: 24px !important; margin-bottom: 6px !important; }
      .sm-title { font-size: 15px !important; left: 28px !important; right: calc(var(--sm-stack) + 8px) !important; }
      .sm-row { height: 64px !important; --sm-overlap: 4px !important; --sm-gap: 3px !important; }
      .sm-tag { top: 19px !important; height: 26px !important; font-size: 10px !important; padding: 0 6px !important; gap: 3px !important; max-width: 110px !important; box-shadow: 0 0 0 3px #ffffff !important; }
      .sm-tag svg { width: 10px !important; height: 10px !important; }
      .sm-progress { top: 23px !important; width: 20px !important; height: 20px !important; }
      .sm-row:before { top: 28px !important; left: 7px !important; width: 7px !important; height: 7px !important; }
    }
  `);
  transient.add(ctrl);
  return ctrl;
}

/* --------------------------------------------------------------------------
 * 3) 快捷入口 —— soft-action-wheel
 * 原组件为 6 个图标环形展开的快捷菜单；这里保留六向弹簧展开动效，换成站点
 * 真实入口与黑白图标。点击后组件会派发 composed 的 radial-menu-action 事件。
 * -------------------------------------------------------------------------- */
const DOCK_ACTIONS = {
  mail: { label: '管理台', hash: '#/admin', icon: '<path d="M3 4h10M3 8h10M3 12h10"/><circle cx="6" cy="4" r="1.3"/><circle cx="10" cy="8" r="1.3"/><circle cx="5.5" cy="12" r="1.3"/>' },
  photos: { label: '市场', hash: '#/market', icon: '<rect x="2" y="2" width="5" height="5"/><rect x="9" y="2" width="5" height="5"/><rect x="2" y="9" width="5" height="5"/><rect x="9" y="9" width="5" height="5"/>' },
  notifications: { label: '站内通知', hash: '#/me?tab=notices', icon: '<path d="M8 2a4 4 0 0 0-4 4v3l-1.5 3h11L12 9V6a4 4 0 0 0-4-4z"/><path d="M6.5 14a1.5 1.5 0 0 0 3 0"/>' },
  messages: { label: '我的', hash: '#/me', icon: '<circle cx="8" cy="6" r="3"/><path d="M3 14c0-2.6 2.2-4.5 5-4.5s5 1.9 5 4.5"/>' },
  calendar: { label: '我的订单', hash: '#/me?tab=orders', icon: '<path d="M4 2h8v12l-2-1.5L8 14l-2-1.5L4 14z"/><path d="M5.5 5h5M5.5 8h5"/>' },
  compose: { label: '挂牌账号', hash: '#/publish', icon: '<path d="M8 3v10M3 8h10"/>' },
};

export function mountQuickDock(host) {
  if (!host) return null;
  host.innerHTML = '';
  const ctrl = mountSoftActionWheel(host);
  const root = ctrl.root;
  addShadowStyle(ctrl, `
    .motion-body { background: transparent !important; }
    .radial-menu-demo { background: transparent !important; pointer-events: none !important; }
    .radial-menu-demo .rm-action, .radial-menu-demo .rm-toggle { pointer-events: auto; }
    .radial-menu-demo[data-variant=soft] .rm-toggle { background: #0a0a0a !important; border: 1px solid #0a0a0a !important; box-shadow: 0 10px 24px rgba(10, 10, 10, .18) !important; }
    .radial-menu-demo[data-variant=soft] .rm-toggle:hover { background: #2a2a28 !important; }
    .radial-menu-demo[data-variant=soft] .rm-toggle .rm-plus:before,
    .radial-menu-demo[data-variant=soft] .rm-toggle .rm-plus:after { background: #ffffff !important; }
    .radial-menu-demo[data-variant=soft] .rm-action { background: #ffffff !important; border: 1px solid #0a0a0a !important; box-shadow: 0 8px 18px rgba(10, 10, 10, .12) !important; }
    .radial-menu-demo[data-variant=soft] .rm-action:hover { background: #ecece6 !important; }
    .radial-menu-demo[data-variant=soft] .rm-icon { fill: none !important; stroke: #0a0a0a !important; stroke-width: 1.15 !important; stroke-linecap: round !important; stroke-linejoin: round !important; width: 74px !important; height: 74px !important; }
  `);

  // 将六个演示图标换成站点真实入口，并标注中文名称（供读屏与 title 提示）。
  root.querySelectorAll('.rm-action').forEach((button) => {
    const action = DOCK_ACTIONS[button.dataset.action];
    if (!action) return;
    button.innerHTML = `<svg class="rm-icon" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.15" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${action.icon}</svg>`;
    button.setAttribute('aria-label', action.label);
    button.title = action.label;
  });
  const toggle = root.querySelector('.rm-toggle');
  if (toggle) {
    toggle.setAttribute('aria-label', '快捷入口');
    toggle.title = '快捷入口';
  }
  host.addEventListener('radial-menu-action', (event) => {
    const action = DOCK_ACTIONS[event.detail && event.detail.action];
    if (!action) return;
    const target = action.hash;
    if (location.hash === target) {
      window.dispatchEvent(new HashChangeEvent('hashchange'));
    } else {
      location.hash = target;
    }
  });
  return ctrl;
}
