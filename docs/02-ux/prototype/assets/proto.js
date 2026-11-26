/* =====================================================================
   砚台文化电商平台 — 低保真原型公共脚本 proto.js  V0.3（2026-11-24：页面清单名称与弹层同步、切换身份后重新加载、底部栏按当前状态计算；对外接口不变）
   负责：交互设计师（总体设计）。第二部分各分包【不要修改本文件】。
   能力：页面清单（单一数据源）、三端外壳（页头 / 菜单 / 页脚）、原型标注条、
        页面状态切换、手机宽度预览、身份与运行环境切换、弹层 / 抽屉、
        通用确认弹窗、Toast、按钮防重复、表单校验辅助、倒计时、金额格式化。
   纯原生 JS，file:// 双击可用；不使用 fetch，不引用外部资源。
   用法见 _template-buyer.html / _template-merchant.html / _template-ops.html。
   ===================================================================== */
(function (W, D) {
  'use strict';
  var P = W.Proto = {};
  P.VERSION = 'V0.3';

  /* ---------- 1. 全量页面清单（与 ux-spec.md 第 3 节一致；改动须同步） ---------- */
  function pg(id, name, end, pkg, role, reqs, sprint, file, layers, sample) {
    return { id: id, name: name, end: end, pkg: pkg, role: role, reqs: reqs, sprint: sprint, file: file, layers: layers || '', sample: !!sample };
  }
  var T = 'buyer-trade', S = 'buyer-service', M = 'merchant', O = 'ops';
  P.PAGES = [
    pg('PG-001', '首页', 'buyer', T, '游客 / 买家', 'REQ-004、REQ-006（搜索框 S2）、REQ-015（砚文化入口 S4）、REQ-016（导购入口 1B）', '1A', 'PG-001-home.html'),
    pg('PG-002', '类目商品列表页', 'buyer', T, '游客 / 买家', 'REQ-004、REQ-010、REQ-042', '1A', 'PG-002-category.html'),
    pg('PG-003', '搜索结果页', 'buyer', T, '游客 / 买家', 'REQ-006、REQ-016', 'S2', 'PG-003-search.html'),
    pg('PG-004', '商品详情页', 'buyer', T, '游客 / 买家', 'REQ-005、REQ-010、REQ-014、REQ-016（1B）、REQ-009（S2）、REQ-025（S2）、REQ-007（S3）、REQ-024（S3）、REQ-042', '1A', 'PG-004-product-detail.html', 'L1 全屏看图；L2 规格选择面板（手机，S2）', true),
    pg('PG-005', '店铺主页', 'buyer', T, '游客 / 买家', 'REQ-007、REQ-016、REQ-024、REQ-042', 'S3', 'PG-005-shop.html'),
    pg('PG-010', '购物车', 'buyer', T, '买家', 'REQ-025、REQ-027、REQ-010、REQ-042', 'S2', 'PG-010-cart.html'),
    pg('PG-011', '确认订单页', 'buyer', T, '买家', 'REQ-026、REQ-027（S2）、REQ-003、REQ-010', '1A', 'PG-011-checkout.html', 'L1 选择收货地址；L2 新增收货地址'),
    pg('PG-012', '收银台', 'buyer', T, '买家', 'REQ-028、REQ-010、REQ-027（S2）、REQ-046（S4）', '1A', 'PG-012-cashier.html', 'L1 模拟支付弹层'),
    pg('PG-013', '支付结果页', 'buyer', T, '买家', 'REQ-028、REQ-046（S4）', '1A', 'PG-013-pay-result.html'),
    pg('PG-014', '支付沙箱收银页（第三方页面示意）', 'buyer', T, '买家', 'REQ-046', 'S4', 'PG-014-sandbox-pay.html'),
    pg('PG-020', '我的订单', 'buyer', T, '买家', 'REQ-030、REQ-029、REQ-033、REQ-027（S2）、REQ-034（售后页签 S2）', '1A', 'PG-020-orders.html'),
    pg('PG-021', '订单详情', 'buyer', T, '买家', 'REQ-030、REQ-026、REQ-028、REQ-029、REQ-032（1B）、REQ-033、REQ-034（S2）、REQ-016（S2）、REQ-024（S3）', '1A', 'PG-021-order-detail.html', 'L1 取消订单；L2 确认收货二次确认'),
    pg('PG-022', '申请售后', 'buyer', T, '买家', 'REQ-034', 'S2', 'PG-022-aftersale-apply.html'),
    pg('PG-023', '售后详情', 'buyer', T, '买家', 'REQ-034、REQ-035', 'S2', 'PG-023-aftersale-detail.html', 'L1 填写退货物流；L2 撤销申请确认'),
    pg('PG-040', 'AI 导购面板（全局停靠面板）', 'buyer', S, '游客 / 买家', 'REQ-016、REQ-017、REQ-018、REQ-021、REQ-014（1B）；REQ-019、REQ-020（S2）；REQ-022（S3）；REQ-023（S4）', '1B', 'PG-040-guide-panel.html'),
    pg('PG-041', '导购历史对话', 'buyer', S, '买家', 'REQ-016、REQ-014', 'S2', 'PG-041-guide-history.html'),
    pg('PG-042', '商家客服会话', 'buyer', S, '买家', 'REQ-024、REQ-022；含本人店铺会话列表（UQ-02）', 'S3', 'PG-042-chat.html', 'L1 选择订单；L2 选择图片（原型模拟）'),
    pg('PG-043', '消息中心（买家）', 'buyer', S, '买家', 'REQ-043', 'S2', 'PG-043-messages.html'),
    pg('PG-044', '文化知识浏览页', 'buyer', S, '游客 / 买家', 'REQ-015', 'S4', 'PG-044-knowledge.html'),
    pg('PG-045', '知识条目详情页', 'buyer', S, '游客 / 买家', 'REQ-013、REQ-015（S4）、REQ-014、REQ-016', '1A', 'PG-045-knowledge-entry.html'),
    pg('PG-050', '登录弹窗（全局）', 'buyer', S, '游客', 'REQ-001、REQ-044（S4）', '1A', 'PG-050-login.html'),
    pg('PG-051', '个人中心', 'buyer', S, '买家', 'REQ-001；「客服会话」入口（S3，UQ-02）', '1A', 'PG-051-account.html'),
    pg('PG-052', '收货地址管理', 'buyer', S, '买家', 'REQ-003', '1A', 'PG-052-address.html', 'L1 地址编辑弹层（PG-011-L2 共用）'),
    pg('PG-053', '账号安全', 'buyer', S, '买家', 'REQ-001', 'S2', 'PG-053-security.html'),
    pg('PG-054', '协议与政策文本页', 'buyer', S, '游客 / 买家 / 申请人', 'REQ-001、REQ-039（S3）', '1A', 'PG-054-agreement.html'),
    pg('PG-055', '内容已不存在提示页', 'buyer', S, '买家', 'REQ-043', 'S2', 'PG-055-not-found.html'),
    pg('PG-060', 'Windows 客户端下载页', 'buyer', S, '游客 / 买家', 'REQ-044', 'S4', 'PG-060-client-download.html'),
    pg('PG-061', '客户端窗口与系统提示', 'buyer', S, '游客 / 买家', 'REQ-044', 'S4', 'PG-061-client-shell.html'),
    pg('PG-062', '客户端设置', 'buyer', S, '买家', 'REQ-045、REQ-044', 'S4', 'PG-062-client-settings.html'),
    pg('PG-063', '桌面通知（示意）', 'buyer', S, '买家', 'REQ-045', 'S4', 'PG-063-desktop-notify.html'),
    pg('PG-101', '商家后台登录', 'merchant', M, '商家 / 申请人', 'REQ-002、REQ-039（S3）', '1A', 'PG-101-merchant-login.html'),
    pg('PG-102', '商家申请账号注册', 'merchant', M, '申请人', 'REQ-039', 'S3', 'PG-102-merchant-register.html'),
    pg('PG-103', '入驻申请（填写与状态）', 'merchant', M, '申请人', 'REQ-039、REQ-040', 'S3', 'PG-103-settle-apply.html'),
    pg('PG-104', '商家后台首页', 'merchant', M, '商家', 'REQ-002、REQ-042（S4）；待办计数入口（UQ-03）：REQ-031、REQ-012、REQ-035（S2）、REQ-043（S2）', '1A', 'PG-104-merchant-home.html'),
    pg('PG-110', '商品管理', 'merchant', M, '商家', 'REQ-008、REQ-009（S2）、REQ-042', '1A', 'PG-110-products.html'),
    pg('PG-111', '孤品发布 / 编辑', 'merchant', M, '商家', 'REQ-008', '1A', 'PG-111-unique-edit.html'),
    pg('PG-112', '标准品发布 / 编辑', 'merchant', M, '商家', 'REQ-009', 'S2', 'PG-112-standard-edit.html'),
    pg('PG-113', '文化档案列表', 'merchant', M, '商家', 'REQ-011、REQ-012', '1A', 'PG-113-archives.html'),
    pg('PG-114', '文化档案编辑与版本', 'merchant', M, '商家', 'REQ-011、REQ-012', '1A', 'PG-114-archive-edit.html'),
    pg('PG-120', '订单管理', 'merchant', M, '商家', 'REQ-031、REQ-032（1B）', '1A', 'PG-120-orders.html', 'L1 发货弹层（PG-121 共用）'),
    pg('PG-121', '订单详情（商家）', 'merchant', M, '商家', 'REQ-031、REQ-026、REQ-032（1B）、REQ-035（S2）', '1A', 'PG-121-order-detail.html', 'L1 修改物流信息'),
    pg('PG-122', '售后管理', 'merchant', M, '商家', 'REQ-035', 'S2', 'PG-122-aftersales.html'),
    pg('PG-123', '售后详情与处理', 'merchant', M, '商家', 'REQ-035、REQ-034', 'S2', 'PG-123-aftersale-detail.html', 'L1 同意并确认退货地址；L2 拒绝'),
    pg('PG-130', '客服工作台', 'merchant', M, '商家', 'REQ-024、REQ-022', 'S3', 'PG-130-service-desk.html', 'L1 选择卡片'),
    pg('PG-131', '消息中心（商家）', 'merchant', M, '商家', 'REQ-043', 'S2', 'PG-131-messages.html'),
    pg('PG-140', '结算台账（本店）', 'merchant', M, '商家', 'REQ-037、REQ-036', 'S2', 'PG-140-settlement.html'),
    pg('PG-141', '结算记录详情（本店）', 'merchant', M, '商家', 'REQ-037、REQ-036', 'S2', 'PG-141-settlement-detail.html'),
    pg('PG-150', '店铺信息', 'merchant', M, '商家', 'REQ-041', 'S3', 'PG-150-shop-info.html', 'L1 退货地址编辑'),
    pg('PG-201', '运营后台登录', 'ops', O, '运营', 'REQ-002', '1A', 'PG-201-ops-login.html'),
    pg('PG-202', '运营后台首页', 'ops', O, '运营', 'REQ-002；待办计数入口（UQ-03）：REQ-012、REQ-028 / REQ-035、REQ-037（S2）、REQ-040（S3）', '1A', 'PG-202-ops-home.html'),
    pg('PG-210', '文化档案审核列表', 'ops', O, '运营', 'REQ-012', '1A', 'PG-210-archive-review.html'),
    pg('PG-211', '文化档案审核详情', 'ops', O, '运营', 'REQ-012、REQ-014', '1A', 'PG-211-archive-review-detail.html', 'L1 驳回；L2 下线生效版本'),
    pg('PG-212', '通用知识条目', 'ops', O, '运营', 'REQ-013', '1A', 'PG-212-knowledge.html'),
    pg('PG-213', '知识条目编辑', 'ops', O, '运营', 'REQ-013', '1A', 'PG-213-knowledge-edit.html'),
    pg('PG-220', '入驻审核列表', 'ops', O, '运营', 'REQ-040', 'S3', 'PG-220-settle-review.html'),
    pg('PG-221', '入驻审核详情', 'ops', O, '运营', 'REQ-040', 'S3', 'PG-221-settle-review-detail.html', 'L1 资质图片查看'),
    pg('PG-230', '结算台账', 'ops', O, '运营', 'REQ-036、REQ-037（S2）、REQ-042（S4）', '1A', 'PG-230-settlement.html', 'L1 执行结算确认（S2）'),
    pg('PG-231', '结算记录详情', 'ops', O, '运营', 'REQ-036、REQ-037（S2）', '1A', 'PG-231-settlement-detail.html'),
    pg('PG-232', '结算批次', 'ops', O, '运营', 'REQ-037', 'S2', 'PG-232-settle-batches.html', 'L1 批次明细抽屉'),
    pg('PG-233', '退款异常', 'ops', O, '运营', 'REQ-028、REQ-035（S2）、REQ-046（S4）', '1A', 'PG-233-refund-exceptions.html', 'L1 退款异常详情抽屉'),
    pg('PG-240', '商品监管', 'ops', O, '运营', 'REQ-042', 'S4', 'PG-240-product-supervise.html', 'L1 商品监管详情抽屉'),
    pg('PG-241', '店铺监管', 'ops', O, '运营', 'REQ-042', 'S4', 'PG-241-shop-supervise.html', 'L1 店铺监管详情抽屉'),
    pg('PG-242', '订单与售后监管', 'ops', O, '运营', 'REQ-042、REQ-035', 'S4', 'PG-242-order-supervise.html'),
    pg('PG-243', '订单监管详情（只读）', 'ops', O, '运营', 'REQ-042、REQ-032', 'S4', 'PG-243-order-supervise-detail.html'),
    pg('PG-250', '导购抽检', 'ops', O, '运营', 'REQ-023', 'S4', 'PG-250-guide-audit.html', 'L1 抽检详情抽屉'),
    pg('PG-260', '佣金与业务参数', 'ops', O, '运营', 'REQ-038', 'S3', 'PG-260-params.html')
  ];
  P.PKGS = {
    'buyer-trade': '分包 A · 买家端交易链路', 'buyer-service': '分包 B · 买家端导购 / 客服 / 消息 / 知识 / 账号 / PC 客户端',
    'merchant': '分包 C · 商家后台', 'ops': '分包 D · 运营后台'
  };
  P.page = function (id) { for (var i = 0; i < P.PAGES.length; i++) if (P.PAGES[i].id === id) return P.PAGES[i]; return null; };
  P.file = function (id) { var p = P.page(id); return p ? p.file : '#'; };

  /* ---------- 2. 导航定义（三端菜单列全，链接到第 3 节的原型文件名） ---------- */
  P.NAV = {
    buyerMain: [
      ['home', '首页', 'PG-001-home.html'], ['yan', '砚台', 'PG-002-category.html#cat=yan'],
      ['tea', '石茶盘（茶海）', 'PG-002-category.html#cat=tea'], ['desk', '案头摆件', 'PG-002-category.html#cat=desk'],
      ['culture', '砚文化', 'PG-044-knowledge.html']
    ],
    merchant: [
      [null, [['PG-104', '首页']]],
      ['商品', [['PG-110', '商品管理'], ['PG-111', '发布孤品'], ['PG-112', '发布标准品'], ['PG-113', '文化档案']]],
      ['交易', [['PG-120', '订单管理', '3'], ['PG-122', '售后管理'], ['PG-130', '客服工作台']]],
      ['资金', [['PG-140', '结算台账']]],
      ['店铺', [['PG-150', '店铺信息'], ['PG-131', '消息中心']]]
    ],
    merchantApplicant: [[null, [['PG-103', '入驻申请']]]],
    ops: [
      [null, [['PG-202', '首页']]],
      ['内容与知识库', [['PG-210', '文化档案审核'], ['PG-212', '通用知识条目']]],
      ['商家', [['PG-220', '入驻审核']]],
      ['结算', [['PG-230', '结算台账'], ['PG-232', '结算批次'], ['PG-233', '退款异常']]],
      ['平台监管', [['PG-240', '商品监管'], ['PG-241', '店铺监管'], ['PG-242', '订单与售后监管']]],
      ['导购', [['PG-250', '导购抽检']]],
      ['系统', [['PG-260', '佣金与业务参数']]]
    ],
    /* 店铺冻结时受限的商家菜单（REQ-002 规则 4、REQ-042 规则 2a、REQ-041 前置条件） */
    merchantFrozenLocked: ['PG-111', 'PG-112', 'PG-150']
  };

  /* ---------- 3. 工具 ---------- */
  function $(s, r) { return (r || D).querySelector(s); }
  function $$(s, r) { return Array.prototype.slice.call((r || D).querySelectorAll(s)); }
  P.$ = $; P.$$ = $$;
  function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  P.esc = esc;
  function store(k, v) {
    try { if (arguments.length === 1) { var r = W.localStorage.getItem('proto.' + k); return r === null ? null : JSON.parse(r); }
      if (v === null) W.localStorage.removeItem('proto.' + k); else W.localStorage.setItem('proto.' + k, JSON.stringify(v)); } catch (e) { return null; }
  }
  P.store = store;
  P.params = function () {
    var o = {}, h = (W.location.hash || '').replace(/^#/, '');
    h.split('&').forEach(function (kv) { if (!kv) return; var i = kv.indexOf('='); if (i < 0) o[decodeURIComponent(kv)] = ''; else o[decodeURIComponent(kv.slice(0, i))] = decodeURIComponent(kv.slice(i + 1)); });
    return o;
  };
  P.param = function (k) { return P.params()[k]; };
  P.setParam = function (k, v) {
    var o = P.params(); if (v === null || v === undefined) delete o[k]; else o[k] = v;
    var s = Object.keys(o).map(function (x) { return encodeURIComponent(x) + '=' + encodeURIComponent(o[x]); }).join('&');
    try { W.history.replaceState(null, '', (s ? '#' + s : W.location.pathname + W.location.search)); } catch (e) { /* file:// 下个别情况失败可忽略 */ }
  };
  /* 金额：¥ + 千分位 + 2 位小数，如 ¥6,800.00 */
  P.money = function (n) {
    var neg = n < 0, s = Math.abs(Number(n)).toFixed(2).split('.');
    return (neg ? '-' : '') + '¥' + s[0].replace(/\B(?=(\d{3})+(?!\d))/g, ',') + '.' + s[1];
  };
  /* 手机号脱敏：前 3 位 + **** + 后 4 位（NFR-008） */
  P.maskPhone = function (p) { p = String(p); return p.length === 11 ? p.slice(0, 3) + '****' + p.slice(7) : p; };
  function pad(n) { return (n < 10 ? '0' : '') + n; }
  /* 倒计时文本：≥ 1 天「X 天 X 小时」；≥ 1 小时「H 小时 MM 分 SS 秒」；否则「MM 分 SS 秒」 */
  P.fmtLeft = function (sec, mode) {
    sec = Math.max(0, Math.floor(sec));
    var d = Math.floor(sec / 86400), h = Math.floor(sec % 86400 / 3600), m = Math.floor(sec % 3600 / 60), s = sec % 60;
    if (mode === 'dh' || (mode !== 'hms' && d > 0)) return d + ' 天 ' + h + ' 小时';
    if (d > 0 || h > 0) return (d * 24 + h) + ' 小时 ' + pad(m) + ' 分 ' + pad(s) + ' 秒';
    return pad(m) + ' 分 ' + pad(s) + ' 秒';
  };
  P.isClient = function () { return D.documentElement.classList.contains('env-client'); };
  P.user = function () { return store('user'); };
  P.mstate = function () { return store('mstate') || 'open'; };

  /* ---------- 4. 初始化 ---------- */
  P.cfg = {};
  P.init = function (cfg) {
    P.cfg = cfg = cfg || {};
    cfg.states = normStates(cfg.states);
    P.end = cfg.end;
    D.body.classList.add('has-pa');
    wrapDeviceView();
    if (cfg.end === 'buyer') applyBuyerPrefs();
    renderBar();
    if (!cfg.noShell) {
      if (cfg.end === 'buyer') renderBuyerShell();
      else if (cfg.end === 'merchant' || cfg.end === 'ops') renderAdminShell();
    }
    /* has-bottombar 由 setState 按当前状态下可见的底部操作栏计算（V0.3，PJ-06） */
    bindCounters(D);
    P.setState(P.param('state') || cfg.defaultState || 'normal', true);
    $$('[data-countdown]').forEach(function (el) { P.countdown(el, +el.getAttribute('data-countdown'), { endState: el.getAttribute('data-countdown-end-state'), mode: el.getAttribute('data-countdown-mode') }); });
    var anchor = P.param('anchor'); if (anchor && D.getElementById(anchor)) setTimeout(function () { D.getElementById(anchor).scrollIntoView({ block: 'start' }); }, 50);
    if (typeof cfg.onReady === 'function') cfg.onReady();
  };
  /* V0.2：在 .device-scroll 外自动包一层 .device-view（页面主体视口，也是尺寸容器），
     使导购面板停靠时页面断点按主体可用宽度计算（ux-spec 6.11 / 6.16）。页面 HTML 不需要改动。 */
  function wrapDeviceView() {
    var sc = $('.device > .device-scroll');
    if (!sc) return;
    var v = D.createElement('div'); v.className = 'device-view';
    sc.parentNode.insertBefore(v, sc); v.appendChild(sc);
  }
  function normStates(st) {
    var def = [['normal', '正常'], ['loading', '加载中'], ['empty', '空数据'], ['error', '加载失败'], ['noauth', '无权限']];
    if (!st) return def;
    return st.map(function (x) { return typeof x === 'string' ? (def.filter(function (d) { return d[0] === x; })[0] || [x, x]) : x; });
  }

  /* 原型标注条 */
  function renderBar() {
    var c = P.cfg, bar = D.createElement('div'); bar.className = 'pa-bar'; bar.id = 'pa-bar';
    var h = '<a href="index.html" title="返回原型索引">◀ 索引</a><span class="pa-id">' + esc(c.id || '模板') + '</span><span class="pa-name">' + esc(c.name || '') + '</span>' +
      '<span class="pa-meta">' + esc(c.reqs || '') + (c.sprint ? ' ｜ 首期 Sprint ' + esc(c.sprint) : '') + '</span>';
    h += '<span class="pa-group"><span>状态</span>' + c.states.map(function (s) { return '<button class="pa-btn" data-pa-state="' + esc(s[0]) + '">' + esc(s[1]) + '</button>'; }).join('') + '</span>';
    if (c.end === 'buyer') {
      var dv = store('device') || 'desktop', u = P.user(), env = store('env') || 'web';
      h += '<span class="pa-group"><span>宽度</span>' + [['desktop', '电脑'], ['360', '360'], ['375', '375'], ['430', '430']].map(function (x) {
        return '<button class="pa-btn' + (dv === x[0] ? ' on' : '') + '" data-pa-device="' + x[0] + '">' + x[1] + '</button>'; }).join('') + '</span>';
      h += '<span class="pa-group"><span>身份</span><button class="pa-btn' + (u ? '' : ' on') + '" data-pa-user="0">游客</button><button class="pa-btn' + (u ? ' on' : '') + '" data-pa-user="1">已登录买家</button></span>';
      h += '<span class="pa-group"><span>运行</span><button class="pa-btn' + (env === 'web' ? ' on' : '') + '" data-pa-env="web">网页</button><button class="pa-btn' + (env === 'client' ? ' on' : '') + '" data-pa-env="client">PC 客户端</button></span>';
    }
    if (c.end === 'merchant' && !c.noShell) {
      var ms = P.mstate();
      h += '<span class="pa-group"><span>店铺</span>' + [['open', '营业中'], ['frozen', '已冻结'], ['applicant', '入驻申请人']].map(function (x) {
        return '<button class="pa-btn' + (ms === x[0] ? ' on' : '') + '" data-pa-mstate="' + x[0] + '">' + x[1] + '</button>'; }).join('') + '</span>';
    }
    bar.innerHTML = h;
    D.body.insertBefore(bar, D.body.firstChild);
  }

  function applyBuyerPrefs() {
    var html = D.documentElement, dv = store('device') || 'desktop', env = store('env') || 'web';
    html.classList.toggle('sim-m', dv !== 'desktop');
    if (dv !== 'desktop') html.style.setProperty('--sim-w', dv + 'px');
    html.classList.toggle('env-client', env === 'client');
    var dev = $('.device');
    if (dev && !$('.device-label')) { var l = D.createElement('div'); l.className = 'device-label'; l.textContent = '手机宽度预览 ' + dv + 'px（Chrome 设备模拟口径，NFR-011）'; D.body.appendChild(l); }
  }

  /* 买家端外壳：PC 客户端标题栏 + 页头 + 页脚 + 导购悬浮按钮 */
  function renderBuyerShell() {
    var hd = $('#shell-header'), ft = $('#shell-footer'), dev = $('.device'), u = P.user(), key = P.cfg.nav;
    if (hd) {
      hd.innerHTML = '<div class="b-client-bar">砚台文化电商平台 · Windows 客户端<span class="grow"></span><span class="wbtn">—</span><span class="wbtn">☐</span><span class="wbtn">✕</span></div>' +
        '<div class="b-header"><div class="in">' +
        '<button class="b-menu-btn" data-act="mnav" title="菜单">≡</button>' +
        '<a class="b-logo" href="PG-001-home.html">砚台文化电商平台</a>' +
        '<nav class="b-nav">' + P.NAV.buyerMain.map(function (n) { return '<a href="' + n[2] + '" class="' + (key === n[0] ? 'on' : '') + '">' + n[1] + '</a>'; }).join('') + '</nav>' +
        '<form class="b-search" data-act-form="search"><input name="q" maxlength="30" placeholder="搜索商品名称、石种、题材、店铺" value="' + esc(P.param('q') || '') + '"><button type="submit">搜索</button></form>' +
        '<div class="b-right">' +
        '<a href="PG-010-cart.html" data-login-required>购物车<span class="badge">2</span></a>' +
        '<a href="PG-020-orders.html" data-login-required>我的订单</a>' +
        '<a href="PG-043-messages.html" data-login-required>消息<span class="badge">3</span></a>' +
        (u ? '<a href="PG-051-account.html" class="bold">' + esc(u.nick) + '</a><a data-act="logout">退出</a>' : '<a data-act="login" class="bold">登录 / 注册</a>') +
        '</div>' +
        '<a class="b-icon-btn plain" href="PG-003-search.html" title="搜索">⌕</a>' +
        '<a class="b-icon-btn plain" ' + (u ? 'href="PG-051-account.html"' : 'data-act="login"') + ' title="我的">我</a>' +
        '</div></div>';
    }
    if (ft) {
      ft.innerHTML = '<div class="b-footer"><div class="in">' +
        '<a href="PG-102-merchant-register.html" data-ext>申请入驻</a>' +
        '<a href="PG-060-client-download.html" class="web-only">下载 Windows 客户端</a>' +
        '<a href="PG-054-agreement.html#doc=user">用户协议</a><a href="PG-054-agreement.html#doc=privacy">隐私政策</a>' +
        '<span>全场包邮 · 仅配送中国大陆</span><span>演示环境，页面数据均为虚构示例</span>' +
        '<a href="index.html">原型索引</a></div></div>';
    }
    if (dev && !P.cfg.noGuide && !$('.b-guide-fab', dev)) {
      var fab = D.createElement('div'); fab.className = 'b-guide-fab'; fab.setAttribute('data-act', 'guide'); fab.innerHTML = 'AI 导购<small>问问我</small>';
      dev.appendChild(fab);
    }
  }

  /* 后台外壳：顶栏 + 左侧菜单 */
  function renderAdminShell() {
    var c = P.cfg, top = $('#shell-top'), side = $('#shell-side'), ms = P.mstate();
    if (!top) { top = D.createElement('div'); top.id = 'shell-top'; D.body.insertBefore(top, $('#pa-bar').nextSibling); }
    if (!side) { side = D.createElement('nav'); side.id = 'shell-side'; D.body.insertBefore(side, top.nextSibling); }
    var th, menu;
    if (c.end === 'merchant') {
      if (ms === 'applicant') {
        th = '<a class="a-brand" href="PG-103-settle-apply.html">商家后台</a><span class="sub">入驻申请</span><div class="a-right"><span>申请账号 ' + P.maskPhone('13955556688') + '</span><a href="PG-101-merchant-login.html">退出</a></div>';
        menu = P.NAV.merchantApplicant;
      } else {
        th = '<a class="a-brand" href="PG-104-merchant-home.html">商家后台</a><b>墨石斋</b>' + (ms === 'frozen' ? '<span class="tag tag-dark">已冻结</span>' : '<span class="tag">营业中</span>') +
          '<div class="a-right"><a href="PG-131-messages.html">消息<span class="badge">5</span></a><span>' + P.maskPhone('13800000101') + '</span><a href="PG-101-merchant-login.html">退出</a></div>';
        menu = P.NAV.merchant;
      }
    } else {
      th = '<a class="a-brand" href="PG-202-ops-home.html">运营后台</a><span class="sub">砚台文化电商平台</span><div class="a-right"><span>运营管理员（admin）</span><a href="PG-201-ops-login.html">退出</a></div>';
      menu = P.NAV.ops;
    }
    top.className = 'a-top'; top.innerHTML = th;
    side.className = 'a-side';
    side.innerHTML = menu.map(function (g) {
      return (g[0] ? '<div class="grp">' + esc(g[0]) + '</div>' : '') + g[1].map(function (it) {
        var locked = c.end === 'merchant' && ms === 'frozen' && P.NAV.merchantFrozenLocked.indexOf(it[0]) >= 0;
        return '<a href="' + P.file(it[0]) + '" class="' + (c.nav === it[0] ? 'on ' : '') + (locked ? 'is-locked' : '') + '"><span>' + esc(it[1]) + '</span>' + (it[2] ? '<span class="badge">' + it[2] + '</span>' : '') + '</a>';
      }).join('');
    }).join('');
    if (c.end === 'merchant' && ms === 'frozen' && !$('#frozen-notice')) {
      var main = $('.a-main');
      if (main) { var n = D.createElement('div'); n.id = 'frozen-notice'; n.className = 'notice-warn';
        n.innerHTML = '店铺已冻结（原因：店铺介绍冒用「博物馆」名义，待提供证明）。冻结期间商品对买家不可见；您仍可处理已有订单的发货、售后、客服回复，并查看结算台账；不能上架商品、提交文化档案、修改店铺信息。';
        main.insertBefore(n, main.firstChild); }
    }
  }

  /* ---------- 5. 页面状态 ---------- */
  P.state = function () { return P._state; };
  P.setState = function (key, silent) {
    P._state = key;
    $$('[data-state]').forEach(function (el) {
      var list = el.getAttribute('data-state').split(/\s+/);
      el.classList.toggle('st-off', list.indexOf(key) < 0);
    });
    $$('[data-pa-state]').forEach(function (b) { b.classList.toggle('on', b.getAttribute('data-pa-state') === key); });
    if (!silent || P.param('state')) P.setParam('state', key === (P.cfg.defaultState || 'normal') ? null : key);
    updateBottombar();
    if (typeof P.cfg.onState === 'function') P.cfg.onState(key);
    updateBottombar();   /* 页面 onState 可能再改显示，计算两次 */
  };
  /* V0.3（PJ-06）：只有当前状态下可见的底部操作栏才让导购悬浮按钮上移 */
  function updateBottombar() {
    var dev = $('.device'); if (!dev) return;
    var on = $$('.b-bottombar', dev).some(function (b) { return !b.closest('.st-off') && !b.closest('.hidden'); });
    dev.classList.toggle('has-bottombar', on);
  }
  P.updateBottombar = updateBottombar;

  /* ---------- 6. 弹层 / 抽屉 / 确认 / Toast ---------- */
  function host() { return $('.device') || D.body; }
  P.open = function (id) {
    var el = typeof id === 'string' ? D.getElementById(id) : id; if (!el) return P.toast('弹层未定义：' + id, 'err');
    if (el.parentNode !== host() && $('.device') && !$('.device').contains(el)) host().appendChild(el);
    el.classList.add('is-open'); return el;
  };
  P.close = function (id) {
    var el = typeof id === 'string' ? D.getElementById(id) : id; if (!el) return;
    el.classList.remove('is-open'); if (el.hasAttribute('data-temp')) el.parentNode.removeChild(el);
  };
  /* 通用确认弹窗。opts: title, content(HTML), okText, cancelText, danger, reason:{label,min,max,placeholder}, onOk(reason) 返回 false 可阻止关闭 */
  P.confirm = function (opts) {
    opts = opts || {};
    var ov = D.createElement('div'); ov.className = 'ov is-open'; ov.setAttribute('data-temp', '');
    var r = opts.reason, min = r ? (r.min || 5) : 0, max = r ? (r.max || 500) : 0;
    if (r) ov.setAttribute('data-static', '');   /* 需填写原因的弹窗点遮罩不关闭（ux-spec 6.2） */
    ov.innerHTML = '<div class="mask"></div><div class="modal" role="dialog"><div class="modal-hd"><span>' + esc(opts.title || '请确认') + '</span><button class="x-btn" data-close>×</button></div>' +
      '<div class="modal-bd">' + (opts.content || '') +
      (r ? '<div class="form-v mt16"><div class="form-row"><div class="lbl req">' + esc(r.label || '原因') + '</div><div class="ctl"><textarea class="ipt" maxlength="' + max + '" data-counter placeholder="' + esc(r.placeholder || ('请填写' + (r.label || '原因') + '（' + min + '–' + max + ' 字）')) + '"></textarea><div class="counter"></div><div class="form-err"></div></div></div></div>' : '') +
      '</div><div class="modal-ft"><button class="btn" data-close>' + esc(opts.cancelText || '取消') + '</button><button class="btn ' + (opts.danger ? 'btn-danger' : 'btn-primary') + '" data-ok>' + esc(opts.okText || '确定') + '</button></div></div>';
    host().appendChild(ov); bindCounters(ov);
    $('[data-ok]', ov).addEventListener('click', function () {
      var val = '';
      if (r) { var ta = $('textarea', ov); val = ta.value.trim(); P.clearErrors(ov);
        if (val.length < min || val.length > max) { P.fieldError(ta, '请填写' + (r.label || '原因') + '（' + min + '–' + max + ' 字）'); return; } }
      var btn = this; P.lock(btn, '处理中…');
      setTimeout(function () { P.unlock(btn); if (opts.onOk && opts.onOk(val) === false) return; P.close(ov); }, opts.delay || 500);
    });
    return ov;
  };
  P.toast = function (msg, type, ms) {
    var h = $('.toast-host', host()); if (!h) { h = D.createElement('div'); h.className = 'toast-host'; host().appendChild(h); }
    var t = D.createElement('div'); t.className = 'toast ' + (type || ''); t.textContent = msg; h.appendChild(t);
    setTimeout(function () { if (t.parentNode) t.parentNode.removeChild(t); }, ms || (type === 'err' ? 3000 : 2000));
  };
  /* 按钮防重复：请求返回前置为不可点击并显示处理中 */
  P.lock = function (btn, text) { if (!btn || btn._locked) return; btn._locked = btn.innerHTML; btn.classList.add('is-loading'); if (text) btn.textContent = text; };
  P.unlock = function (btn) { if (!btn || !btn._locked) return; btn.innerHTML = btn._locked; btn._locked = null; btn.classList.remove('is-loading'); };
  P.submit = function (btn, fn, ms, text) { if (btn && btn._locked) return; P.lock(btn, text || '提交中…'); setTimeout(function () { P.unlock(btn); if (fn) fn(); }, ms || 800); };

  /* ---------- 7. 表单校验辅助 ---------- */
  P.fieldError = function (el, msg) {
    el = typeof el === 'string' ? $(el) : el; if (!el) return;
    var row = el.closest('.form-row') || el.parentNode; row.classList.add('has-err');
    var e = $('.form-err', row); if (!e) { e = D.createElement('div'); e.className = 'form-err'; (el.closest('.ctl') || row).appendChild(e); }
    e.textContent = msg;
  };
  P.clearErrors = function (scope) { $$('.has-err', scope || D).forEach(function (r) { r.classList.remove('has-err'); }); var s = $('.err-summary', scope || D); if (s) s.parentNode.removeChild(s); };
  /* 声明式规则：data-required="提示" data-minlen / data-maxlen + data-len-msg、data-pattern + data-pattern-msg。返回错误数组 */
  P.validate = function (scope, opts) {
    scope = typeof scope === 'string' ? $(scope) : scope; P.clearErrors(scope); var errs = [];
    $$('[data-required],[data-pattern],[data-minlen]', scope).forEach(function (el) {
      if (el.closest('.st-off')) return;
      var v = el.type === 'checkbox' ? (el.checked ? '1' : '') : (el.value || '').trim(), msg = null;
      if (el.hasAttribute('data-required') && !v) msg = el.getAttribute('data-required') || '此项为必填';
      else if (v && el.hasAttribute('data-minlen') && (v.length < +el.getAttribute('data-minlen') || v.length > +(el.getAttribute('data-maxlen') || 1e9))) msg = el.getAttribute('data-len-msg');
      else if (v && el.hasAttribute('data-pattern') && !new RegExp(el.getAttribute('data-pattern')).test(v)) msg = el.getAttribute('data-pattern-msg');
      if (msg) { P.fieldError(el, msg); var row = el.closest('.form-row'); var lb = row && $('.lbl', row); errs.push({ el: el, label: lb ? lb.textContent.replace(/^\*\s*/, '') : '', msg: msg }); }
    });
    if (errs.length && (!opts || opts.summary !== false)) {
      var box = D.createElement('div'); box.className = 'err-summary';
      box.innerHTML = '<b>以下 ' + errs.length + ' 项需要修改：</b><ol>' + errs.map(function (x, i) { return '<li><a data-err-idx="' + i + '">' + esc(x.label ? x.label + '：' : '') + esc(x.msg) + '</a></li>'; }).join('') + '</ol>';
      scope.insertBefore(box, scope.firstChild);
      $$('[data-err-idx]', box).forEach(function (a) { a.addEventListener('click', function () { var t = errs[+a.getAttribute('data-err-idx')].el; t.scrollIntoView({ block: 'center' }); t.focus && t.focus(); }); });
      errs[0].el.scrollIntoView({ block: 'center' });
    }
    return errs;
  };
  function bindCounters(scope) {
    $$('[data-counter]', scope).forEach(function (el) {
      if (el._cnt) return; el._cnt = true;
      var row = el.closest('.ctl') || el.parentNode, c = $('.counter', row);
      if (!c) { c = D.createElement('div'); c.className = 'counter'; el.insertAdjacentElement('afterend', c); }
      var upd = function () { c.textContent = el.value.length + ' / ' + (el.getAttribute('maxlength') || '∞'); };
      el.addEventListener('input', upd); upd();
    });
  }
  P.bindCounters = bindCounters;

  /* ---------- 8. 倒计时 ---------- */
  P.countdown = function (el, sec, opts) {
    opts = opts || {}; var end = Date.now() + sec * 1000;
    function tick() {
      var left = Math.round((end - Date.now()) / 1000);
      el.textContent = P.fmtLeft(left, opts.mode);
      el.classList.toggle('is-urgent', left <= 300 && opts.mode !== 'dh');
      if (left <= 0) { clearInterval(el._cd); if (opts.endState) P.setState(opts.endState); if (opts.onEnd) opts.onEnd(); }
    }
    clearInterval(el._cd); tick(); el._cd = setInterval(tick, 1000);
  };

  /* ---------- 9. 登录拦截（买家端） ---------- */
  P.setUser = function (u) { store('user', u); if (P.end === 'buyer' && !P.cfg.noShell) renderBuyerShell(); $$('[data-pa-user]').forEach(function (b) { b.classList.toggle('on', (b.getAttribute('data-pa-user') === '1') === !!u); }); if (P.cfg.onUser) P.cfg.onUser(u); };
  P.requireLogin = function (cb) {
    if (P.user()) return cb && cb();
    if (W.BuyerWidgets && W.BuyerWidgets.login) return W.BuyerWidgets.login.open({ onSuccess: cb });
    P.confirm({ title: '请先登录', content: '该操作需要登录（登录弹窗见 PG-050）。原型中点击「模拟登录」即视为登录成功。', okText: '模拟登录', onOk: function () { P.setUser({ nick: '砚友0001', phone: '13800000001' }); if (cb) cb(); } });
  };
  P.go = function (url) { W.location.href = url; };

  /* ---------- 10. 事件委托 ---------- */
  D.addEventListener('click', function (e) {
    var t = e.target, el;
    if (!t.closest) return;
    if ((el = t.closest('[data-login-required]')) && P.end === 'buyer' && !P.user()) {
      e.preventDefault(); e.stopPropagation();
      P.requireLogin(function () { var h = el.getAttribute('href'); if (el.tagName === 'A' && h && h !== '#') W.location.href = h; else el.click(); });
      return;
    }
    if ((el = t.closest('[data-ext]')) && P.isClient()) { e.preventDefault(); e.stopPropagation(); P.toast('已在系统默认浏览器中打开「' + el.textContent.trim() + '」（REQ-044 规则 3）'); return; }
    if ((el = t.closest('[data-pa-state]'))) return P.setState(el.getAttribute('data-pa-state'));
    if ((el = t.closest('[data-pa-device]'))) { store('device', el.getAttribute('data-pa-device')); return W.location.reload(); }
    if ((el = t.closest('[data-pa-env]'))) { store('env', el.getAttribute('data-pa-env')); return W.location.reload(); }
    if ((el = t.closest('[data-pa-mstate]'))) { store('mstate', el.getAttribute('data-pa-mstate')); return W.location.reload(); }
    if ((el = t.closest('[data-pa-user]'))) {   /* V0.3（PJ-01）：切换身份后整页重新加载，避免登录弹窗等残留 */
      var on = el.getAttribute('data-pa-user') === '1';
      if (!on && W.BuyerWidgets && W.BuyerWidgets.guide) W.BuyerWidgets.guide.reset();   /* 切为游客 = 退出登录，清空导购对话（REQ-016 规则 9） */
      store('user', on ? { nick: '砚友0001', phone: '13800000001' } : null);
      return W.location.reload();
    }
    if ((el = t.closest('[data-act]'))) {
      var act = el.getAttribute('data-act');
      if (act === 'login') { e.preventDefault(); return P.requireLogin(function () { P.toast('登录成功', 'ok'); }); }
      if (act === 'logout') { e.preventDefault(); P.setUser(null); if (W.BuyerWidgets && W.BuyerWidgets.guide) W.BuyerWidgets.guide.reset(); return P.toast('已退出登录'); }
      if (act === 'guide') { e.preventDefault(); return W.BuyerWidgets && W.BuyerWidgets.guide ? W.BuyerWidgets.guide.open() : P.toast('导购面板见 PG-040（需引入 buyer-widgets.js）'); }
      if (act === 'mnav') { e.preventDefault(); return openMobileNav(); }
    }
    if ((el = t.closest('[data-open]'))) { e.preventDefault(); P.open(el.getAttribute('data-open')); return; }
    if ((el = t.closest('[data-close]'))) { e.preventDefault(); P.close(el.closest('.ov')); return; }
    if ((el = t.closest('.ov.is-open > .mask'))) { var ov = el.parentNode; if (!ov.hasAttribute('data-static')) P.close(ov); return; }
    if ((el = t.closest('[data-goto-state]'))) { e.preventDefault(); P.setState(el.getAttribute('data-goto-state')); return; }
    if ((el = t.closest('[data-confirm]'))) {
      e.preventDefault(); var src = el;
      P.confirm({ title: el.getAttribute('data-confirm-title'), content: esc(el.getAttribute('data-confirm')), okText: el.getAttribute('data-confirm-ok'), danger: el.hasAttribute('data-danger'),
        reason: el.hasAttribute('data-reason') ? { label: el.getAttribute('data-reason'), min: +el.getAttribute('data-reason-min') || 5, max: +el.getAttribute('data-reason-max') || 500 } : null,
        onOk: function () { after(src); } });
      return;
    }
    if ((el = t.closest('[data-submit]'))) { e.preventDefault(); var s = el; P.submit(s, function () { after(s); }, +s.getAttribute('data-submit') || 800); return; }
    if ((el = t.closest('[data-toast]'))) { e.preventDefault(); P.toast(el.getAttribute('data-toast'), el.getAttribute('data-toast-type')); return; }
    if ((el = t.closest('a[href="#"]'))) e.preventDefault();
  }, true);
  function after(el) {
    var ov = el.closest('.ov');
    if (el.hasAttribute('data-after-close') && ov) P.close(ov);
    if (el.getAttribute('data-after-state')) P.setState(el.getAttribute('data-after-state'));
    if (el.getAttribute('data-after-toast')) P.toast(el.getAttribute('data-after-toast'), el.getAttribute('data-after-toast-type') || 'ok');
    if (el.getAttribute('data-after-go')) setTimeout(function () { W.location.href = el.getAttribute('data-after-go'); }, el.getAttribute('data-after-toast') ? 600 : 0);
  }
  D.addEventListener('submit', function (e) {
    var f = e.target; if (f.getAttribute('data-act-form') !== 'search') return;
    e.preventDefault(); var ipt = f.querySelector('input'), q = ipt.value.trim();
    if (!q) { ipt.classList.add('is-err'); ipt.value = ''; ipt.placeholder = '请输入关键词'; return; }   /* REQ-006：关键词为空不发起搜索 */
    W.location.href = 'PG-003-search.html#q=' + encodeURIComponent(q);
  });
  D.addEventListener('keydown', function (e) { if (e.key === 'Escape') { var o = $$('.ov.is-open'); if (o.length && !o[o.length - 1].hasAttribute('data-static')) P.close(o[o.length - 1]); } });
  function openMobileNav() {
    var u = P.user(), ov = D.createElement('div'); ov.className = 'ov is-open'; ov.setAttribute('data-temp', '');
    var links = P.NAV.buyerMain.map(function (n) { return '<a href="' + n[2] + '">' + n[1] + '</a>'; }).join('') +
      '<hr><a href="PG-003-search.html">搜索商品</a><a href="PG-010-cart.html" data-login-required>购物车</a><a href="PG-020-orders.html" data-login-required>我的订单</a>' +
      '<a href="PG-043-messages.html" data-login-required>消息中心</a><a href="PG-051-account.html" data-login-required>个人中心</a>' +
      (u ? '<a data-act="logout">退出登录（' + esc(u.nick) + '）</a>' : '<a data-act="login">登录 / 注册</a>');
    ov.innerHTML = '<div class="mask"></div><div class="drawer drawer-left"><div class="drawer-hd">菜单<button class="x-btn" data-close>×</button></div><div class="drawer-bd col m-nav">' + links + '</div></div>';
    host().appendChild(ov);
    $$('.m-nav a', ov).forEach(function (a) { a.style.cssText = 'display:block;padding:10px 4px;text-decoration:none;border-bottom:1px solid #eee'; });
  }
})(window, document);
