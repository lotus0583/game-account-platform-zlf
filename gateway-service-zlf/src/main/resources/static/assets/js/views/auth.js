/* 登录 / 注册 */

import { api, session } from '../api.js';
import {
  clearErrors, escapeHtml, fieldError, formValues, navigate, setLoading, toast,
} from '../ui.js';

function nextTarget(query) {
  const next = query.get('next') || '';
  if (next && next.startsWith('/')) return next;
  return '/market';
}

function errorLine(name) {
  return `<div class="field-error" data-error="${name}"></div>`;
}

export async function renderLogin({ root, query }) {
  const next = nextTarget(query);
  if (session.loggedIn) {
    navigate(`#${next}`);
    return;
  }

  root.innerHTML = `<div class="auth-grid">
    <section class="auth-left">
      <span class="auth-watermark" aria-hidden="true">ZLF</span>
      <div>
        <div class="auth-top">
          <p class="auth-kicker">ZLF EXCHANGE / 课程设计项目</p>
          <span class="auth-edition">MONO · 黑白版</span>
        </div>
        <h1>账号的挂牌、审核，<br><em>交割</em>摆在这张台面上。</h1>
        <p class="auth-lead">卖家挂牌，管理员审核，买家下单，系统锁定账号。确认交易后，账号售出或归还。金额由服务端计算，每一次状态变更都会留档。</p>
        <ol class="auth-steps">
          <li><span class="step-no">01</span><span>注册账号，卖家与买家是同一类用户，可同时挂牌与购买。</span></li>
          <li><span class="step-no">02</span><span>卖家发布账号，填写大区、段位、价格与外部展示链接。</span></li>
          <li><span class="step-no">03</span><span>管理员审核，通过后才进入在售列表。</span></li>
          <li><span class="step-no">04</span><span>买家下单，账号立即锁定，同一条账号不会重复成交。</span></li>
          <li><span class="step-no">05</span><span>支付、确认交易、评价，卖家信用分随之变动。</span></li>
        </ol>
      </div>
      <p class="auth-foot"><span>交易为模拟，不涉及真实支付</span><span>数据保存在本地 MySQL</span><span>zlf / WEFW-XYES</span></p>
    </section>

    <section class="auth-right">
      <div class="auth-panel">
        <div class="auth-tabs" role="tablist" aria-label="登录或注册">
          <button type="button" class="auth-tab" role="tab" id="tab-login" aria-selected="true" aria-controls="panel-login">登录</button>
          <button type="button" class="auth-tab" role="tab" id="tab-register" aria-selected="false" aria-controls="panel-register">注册</button>
        </div>

        <div id="panel-login" role="tabpanel" aria-labelledby="tab-login">
          <h2>回到账号图录</h2>
          <p class="panel-note">使用注册时的用户名与密码登录。</p>
          <form id="login-form" novalidate>
            <div class="field">
              <label for="login-username">用户名</label>
              <input class="input" id="login-username" name="username" autocomplete="username" placeholder="4 至 20 个字符">
              ${errorLine('username')}
            </div>
            <div class="field">
              <label for="login-password">密码</label>
              <input class="input" id="login-password" name="password" type="password" autocomplete="current-password" placeholder="6 至 20 个字符">
              ${errorLine('password')}
            </div>
            <button class="btn btn-block" type="submit">登录账号</button>
          </form>

          <details class="demo-table">
            <summary>演示账号（密码均为 123456）</summary>
            <table>
              <thead><tr><th>用户名</th><th>角色</th><th></th></tr></thead>
              <tbody>
                <tr><td class="mono">admin</td><td>管理员</td><td><button type="button" class="btn-ghost btn-sm" data-fill="admin">填入</button></td></tr>
                <tr><td class="mono">seller01</td><td>卖家</td><td><button type="button" class="btn-ghost btn-sm" data-fill="seller01">填入</button></td></tr>
                <tr><td class="mono">seller02</td><td>卖家</td><td><button type="button" class="btn-ghost btn-sm" data-fill="seller02">填入</button></td></tr>
                <tr><td class="mono">buyer01</td><td>买家</td><td><button type="button" class="btn-ghost btn-sm" data-fill="buyer01">填入</button></td></tr>
                <tr><td class="mono">buyer02</td><td>买家</td><td><button type="button" class="btn-ghost btn-sm" data-fill="buyer02">填入</button></td></tr>
              </tbody>
            </table>
          </details>
        </div>

        <div id="panel-register" role="tabpanel" aria-labelledby="tab-register" hidden>
          <h2>创建账号</h2>
          <p class="panel-note">一个账号同时可以挂牌与购买。</p>
          <form id="register-form" novalidate>
            <div class="field">
              <label for="reg-username">用户名 <span class="req">*</span></label>
              <input class="input" id="reg-username" name="username" autocomplete="username" placeholder="4 至 20 个字符，登录用">
              ${errorLine('username')}
            </div>
            <div class="field">
              <label for="reg-nickname">昵称 <span class="req">*</span></label>
              <input class="input" id="reg-nickname" name="nickname" autocomplete="nickname" placeholder="显示在挂牌与订单中的名字">
              ${errorLine('nickname')}
            </div>
            <div class="form-grid">
              <div class="field">
                <label for="reg-password">密码 <span class="req">*</span></label>
                <input class="input" id="reg-password" name="password" type="password" autocomplete="new-password" placeholder="6 至 20 个字符">
                ${errorLine('password')}
              </div>
              <div class="field">
                <label for="reg-password2">确认密码 <span class="req">*</span></label>
                <input class="input" id="reg-password2" name="password2" type="password" autocomplete="new-password" placeholder="再输一次">
                ${errorLine('password2')}
              </div>
            </div>
            <div class="field">
              <label for="reg-phone">手机号</label>
              <input class="input" id="reg-phone" name="phone" inputmode="numeric" autocomplete="tel" placeholder="选填，11 位手机号">
              ${errorLine('phone')}
            </div>
            <div class="field">
              <label for="reg-email">邮箱</label>
              <input class="input" id="reg-email" name="email" type="email" autocomplete="email" placeholder="选填">
              ${errorLine('email')}
            </div>
            <button class="btn btn-block" type="submit" data-register-submit>注册并登录</button>
          </form>
        </div>
      </div>
    </section>
  </div>`;

  const tabs = [
    { tab: root.querySelector('#tab-login'), panel: root.querySelector('#panel-login') },
    { tab: root.querySelector('#tab-register'), panel: root.querySelector('#panel-register') },
  ];
  tabs.forEach(({ tab, panel }) => {
    tab.addEventListener('click', () => {
      tabs.forEach((item) => {
        const active = item.tab === tab;
        item.tab.setAttribute('aria-selected', String(active));
        item.panel.hidden = !active;
      });
      const firstInput = panel.querySelector('input');
      if (firstInput) firstInput.focus();
    });
  });

  const loginForm = root.querySelector('#login-form');
  loginForm.addEventListener('submit', async (event) => {
    event.preventDefault();
    clearErrors(loginForm);
    const data = formValues(loginForm);
    const username = String(data.username || '').trim();
    const password = String(data.password || '');
    let valid = true;
    if (!username) { fieldError(loginForm, 'username', '请输入用户名'); valid = false; }
    if (!password) { fieldError(loginForm, 'password', '请输入密码'); valid = false; }
    if (!valid) return;
    const submit = loginForm.querySelector('button[type="submit"]');
    submit.disabled = true;
    setLoading(true);
    try {
      const result = await api.login(username, password);
      session.save(result.token, result.user);
      toast(`已登录为 ${result.user.nickname || result.user.username}`, 'ok');
      navigate(`#${next}`);
    } catch (err) {
      fieldError(loginForm, 'password', err.message || '登录失败');
    } finally {
      setLoading(false);
      submit.disabled = false;
    }
  });

  root.querySelectorAll('[data-fill]').forEach((button) => {
    button.addEventListener('click', () => {
      root.querySelector('#login-username').value = button.dataset.fill;
      root.querySelector('#login-password').value = '123456';
      toast('已填入演示账号，点登录即可', 'ok');
    });
  });

  const registerForm = root.querySelector('#register-form');
  registerForm.addEventListener('submit', async (event) => {
    event.preventDefault();
    clearErrors(registerForm);
    const data = formValues(registerForm);
    const username = String(data.username || '').trim();
    const nickname = String(data.nickname || '').trim();
    const password = String(data.password || '');
    const password2 = String(data.password2 || '');
    const phone = String(data.phone || '').trim();
    const email = String(data.email || '').trim();
    let valid = true;
    if (username.length < 4 || username.length > 20) { fieldError(registerForm, 'username', '用户名需为 4 至 20 个字符'); valid = false; }
    if (!nickname) { fieldError(registerForm, 'nickname', '请输入昵称'); valid = false; }
    if (password.length < 6 || password.length > 20) { fieldError(registerForm, 'password', '密码需为 6 至 20 个字符'); valid = false; }
    if (password2 !== password) { fieldError(registerForm, 'password2', '两次输入的密码不一致'); valid = false; }
    if (phone && !/^1\d{10}$/.test(phone)) { fieldError(registerForm, 'phone', '手机号需为 11 位数字'); valid = false; }
    if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) { fieldError(registerForm, 'email', '邮箱格式不正确'); valid = false; }
    if (!valid) return;

    const submit = registerForm.querySelector('[data-register-submit]');
    submit.disabled = true;
    setLoading(true);
    try {
      await api.register({ username, password, nickname, phone: phone || null, email: email || null });
      const result = await api.login(username, password);
      session.save(result.token, result.user);
      toast('注册成功，已为你登录', 'ok');
      navigate('#/market');
    } catch (err) {
      const code = err.code;
      if (code === 1001) fieldError(registerForm, 'username', err.message);
      else if (/手机号/.test(err.message)) fieldError(registerForm, 'phone', err.message);
      else fieldError(registerForm, 'username', err.message || '注册失败');
    } finally {
      setLoading(false);
      submit.disabled = false;
    }
  });

  const first = root.querySelector('#login-username');
  if (first) first.focus();
}
