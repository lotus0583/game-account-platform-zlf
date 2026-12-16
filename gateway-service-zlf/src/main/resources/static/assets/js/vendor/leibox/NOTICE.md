# LeiBox 组件来源声明 / NOTICE

本项目前端「账号图录 · MONO 黑白版」使用了 LeiBox（https://leibox.pantoria.cn）的 vanilla 原生 DOM 组件源码包，
仅做以下适配：统一黑白配色与排版、修改文案与操作回调、挂载位置与尺寸调整、去除演示用状态文案。
未修改组件的核心动效算法与源码声明；以下为各组件的来源、设计参考与许可说明（取自 LeiBox 实时目录 / 组件详情，2026-12-16）。

## 1. ai-generating · 点阵加载（Dot Grid Loader）
- 用途：市场列表、账号档案与路由切换的加载反馈（loading 状态）。
- 来源：LeiBox · ai-generating（vanilla），https://leibox.pantoria.cn/docs/animations/ai-generating
- 实现/来源说明：LeiBox 组件包；保留源码声明。
- 许可：Retain source notices and design-reference attribution; no blanket license is assigned by the catalog.
- 项目内位置：assets/js/vendor/leibox/ai-generating/AiImageGenerationEngine.js（原样引入，共享 motion-runtime.js）

## 2. soft-action-wheel · 柔光环形菜单展开（Soft Action Wheel）
- 用途：市场 / 账号档案页右下角的「快捷入口」浮动菜单（市场、挂牌、我的、订单、通知、管理台）。
- 来源：LeiBox · soft-action-wheel（vanilla），https://leibox.pantoria.cn/docs/animations/soft-action-wheel
- 设计参考：https://x.com/withAnimationUI/status/2110643020890849625/video/1 ，设计作者 withAnimation
- 实现说明：Variant of the local native radial-menu core, with independently reconstructed SVGs and light-surface styling; no original author source obtained.
- 许可：Original design license not supplied or independently verified; the reference video is retained only for internal comparison.
- 项目内位置：assets/js/vendor/leibox/soft-action-wheel/SoftActionWheelEngine.js（保留原声明，共享 motion-runtime.js；文案/图标/回调由 assets/js/leibox.js 适配）

## 3. stacked-metadata · 标签叠放展开（Stacked Metadata Tags）
- 用途：市场页「交易流程 / HOW IT WORKS」步骤带（5 步流程，悬停 / 聚焦展开步骤标签）。
- 来源：LeiBox · stacked-metadata（vanilla），https://leibox.pantoria.cn/docs/animations/stacked-metadata
- 设计参考：https://x.com/gabriell_lab/status/2117611847805272267/video/1 ，设计作者 Gabriel
- 实现说明：Independent scoped DOM/CSS implementation with a measured analytic damped spring, velocity-preserving interruptions and six framework lifecycle wrappers. No original footage, remote assets or author implementation is distributed.
- 许可：Design reference by Gabriel; no author code or redistribution permission is claimed. Independently written DOM/CSS implementation. Lucide icons retain ISC and embedded Inter retains OFL. Original footage and extracted frames stay internal.
- 项目内位置：assets/js/vendor/leibox/stacked-metadata/StackedMetadataEngine.js（保留原声明，共享 motion-runtime.js；主题/文案由 assets/js/leibox.js 适配）

## 共享运行时
- assets/js/vendor/leibox/motion-runtime.js：由 LeiBox 组件包中的 motion-runtime.ts 经 Node.js 类型剥离（stripTypeScriptTypes）生成，行为不变；仅由各 engine 共享引用。
- 组件源码包通过 LeiBox 官方脚本（skills/前端ui美化/scripts/leibox.mjs pull <slug> --framework vanilla）获取，下载时间 2026-12-16。
- 页面设计（黑白视觉系统、排版、布局、图版、响应式、文案）为本项目自有实现；LeiBox 组件仅用于上述三个明确的交互位置。
