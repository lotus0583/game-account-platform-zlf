/* 接口层：与网关下的三个微服务通信，统一处理 JWT、查询串、错误码。
   页面由网关同源托管（http://localhost:8080/）；开发时可从 5173 端口访问。 */

/* 页面由网关同源托管（http://localhost:8080/），接口走同源 /api/**；
   本地开发时由 5173 端口的静态服务器把 /api 反向代理到网关，同样同源。 */
const API_BASE = location.protocol === 'file:' ? 'http://127.0.0.1:8080' : '';

const TOKEN_KEY = 'zlf.token';
const USER_KEY = 'zlf.user';

const listeners = new Set();
let sessionExpiredHandler = null;

function readJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch (err) {
    return fallback;
  }
}

function loadSession() {
  return {
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: readJson(USER_KEY, null),
  };
}

export const session = {
  ...loadSession(),
  get loggedIn() {
    return Boolean(this.token && this.user);
  },
  get admin() {
    return Boolean(this.user && this.user.role === 'ADMIN');
  },
  save(token, user) {
    this.token = token;
    this.user = user;
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(USER_KEY, JSON.stringify(user));
    listeners.forEach((fn) => fn(this));
  },
  updateUser(user) {
    this.user = user;
    localStorage.setItem(USER_KEY, JSON.stringify(user));
    listeners.forEach((fn) => fn(this));
  },
  clear() {
    this.token = '';
    this.user = null;
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    listeners.forEach((fn) => fn(this));
  },
  subscribe(fn) {
    listeners.add(fn);
    return () => listeners.delete(fn);
  },
};

export function onSessionExpired(fn) {
  sessionExpiredHandler = fn;
}

function buildQuery(query) {
  if (!query) return '';
  const params = new URLSearchParams();
  Object.keys(query).forEach((key) => {
    const value = query[key];
    if (value === undefined || value === null || value === '') return;
    params.append(key, value);
  });
  const text = params.toString();
  return text ? `?${text}` : '';
}

export async function request(method, path, options = {}) {
  const { body, query, silent401 } = options;
  const headers = { Accept: 'application/json' };
  let payload;
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
    payload = JSON.stringify(body);
  }
  if (session.token) headers.Authorization = `Bearer ${session.token}`;

  let response;
  try {
    response = await fetch(`${API_BASE}${path}${buildQuery(query)}`, {
      method,
      headers,
      body: payload,
    });
  } catch (err) {
    throw new ApiError('无法连接服务，请确认网关与微服务已启动', 0);
  }

  let json = null;
  try {
    json = await response.json();
  } catch (err) {
    json = null;
  }

  const ok = response.ok && (!json || json.code === 200);
  if (ok) return json ? json.data : null;

  const message = (json && json.message) || `请求失败（HTTP ${response.status}）`;
  const code = (json && json.code) || response.status;
  if (response.status === 401 && !silent401) {
    session.clear();
    if (sessionExpiredHandler) sessionExpiredHandler(message);
  }
  throw new ApiError(message, code);
}

export class ApiError extends Error {
  constructor(message, code) {
    super(message);
    this.code = code;
  }
}

const get = (path, query) => request('GET', path, { query });
const post = (path, body) => request('POST', path, { body });
const postAuth = (path, body) => request('POST', path, { body, silent401: true });
const put = (path, body) => request('PUT', path, { body });
const del = (path) => request('DELETE', path);

/* 用户服务 */
export const api = {
  login: (username, password) => postAuth('/api/users-zlf/login', { username, password }),
  register: (dto) => postAuth('/api/users-zlf/register', dto),
  logout: () => postAuth('/api/users-zlf/logout'),
  me: () => get('/api/users-zlf/me', null),
  publicUser: (id) => get(`/api/users-zlf/${id}`),
  updateUser: (id, dto) => put(`/api/users-zlf/${id}`, dto),
  changePassword: (dto) => put('/api/users-zlf/password', dto),
  userStatus: (id) => get(`/api/users-zlf/${id}/status`),
  listUsers: (query) => get('/api/users-zlf', query),
  setUserStatus: (id, status) => put(`/api/users-zlf/${id}/status`, { status }),
  userStatistics: () => get('/api/users-zlf/statistics'),
  loginLogs: (id, query) => get(`/api/users-zlf/${id}/login-logs`, query),

  /* 商品（账号）服务 */
  categories: () => get('/api/categories-zlf'),
  createCategory: (dto) => post('/api/categories-zlf', dto),
  updateCategory: (id, dto) => put(`/api/categories-zlf/${id}`, dto),
  games: (query) => get('/api/games-zlf', query),
  game: (id) => get(`/api/games-zlf/${id}`),
  createGame: (dto) => post('/api/games-zlf', dto),
  updateGame: (id, dto) => put(`/api/games-zlf/${id}`, dto),

  accounts: (query) => get('/api/accounts-zlf', query),
  account: (id) => get(`/api/accounts-zlf/${id}`),
  createAccount: (dto) => post('/api/accounts-zlf', dto),
  updateAccount: (id, dto) => put(`/api/accounts-zlf/${id}`, dto),
  deleteAccount: (id) => del(`/api/accounts-zlf/${id}`),
  auditAccount: (id, dto) => put(`/api/accounts-zlf/${id}/audit`, dto),
  offlineAccount: (id) => put(`/api/accounts-zlf/${id}/offline`),
  onlineAccount: (id) => put(`/api/accounts-zlf/${id}/online`),
  mine: (query) => get('/api/accounts-zlf/mine', query),
  favorite: (id) => post(`/api/accounts-zlf/${id}/favorite`),
  unfavorite: (id) => del(`/api/accounts-zlf/${id}/favorite`),
  favorites: (query) => get('/api/favorites-zlf', query),
  hotAccounts: (limit) => get('/api/accounts-zlf/hot', { limit }),
  reportAccount: (id, dto) => post(`/api/accounts-zlf/${id}/report`, dto),
  accountStatistics: () => get('/api/accounts-zlf/statistics'),
  reports: (query) => get('/api/reports-zlf', query),
  handleReport: (id, dto) => put(`/api/reports-zlf/${id}/handle`, dto),

  /* 订单服务 */
  createOrder: (dto) => post('/api/orders-zlf', dto),
  order: (id) => get(`/api/orders-zlf/${id}`),
  orders: (query) => get('/api/orders-zlf', query),
  payOrder: (id, dto) => put(`/api/orders-zlf/${id}/pay`, dto || { payMethod: 'MOCK' }),
  cancelOrder: (id, dto) => put(`/api/orders-zlf/${id}/cancel`, dto),
  confirmOrder: (id) => put(`/api/orders-zlf/${id}/confirm`),
  reviewOrder: (id, dto) => post(`/api/orders-zlf/${id}/review`, dto),
  orderStatistics: () => get('/api/orders-zlf/statistics'),
  orderLogs: (id) => get(`/api/orders-zlf/${id}/logs`),
  notifications: (query) => get('/api/notifications-zlf', query),
  readNotification: (id) => put(`/api/notifications-zlf/${id}/read`),
  readAllNotifications: () => put('/api/notifications-zlf/read-all'),
};

export { API_BASE };
