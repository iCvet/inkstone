/* =====================================================================
   买家端全局组件：AI 导购面板（PG-040 基线）+ 登录弹窗（PG-050 基线）
   V0.1（2026-11-21）总体设计提供，可跑通 G-1 演示第 1–2 步与「未登录拦截 → 登录 → 继续原操作」。
   第二部分由「分包 B · buyer-service」细化（更多回答样例、限流 / 繁忙 / 转人工等状态），
   但须保持下列对外接口不变，供其他分包页面调用：
     BuyerWidgets.guide.open({ context?, ask? })   打开导购；ask 为要直接发送的问题（快捷问题）
     BuyerWidgets.guide.close() / .reset()          关闭 / 清空（退出登录时调用）
     BuyerWidgets.login.open({ onSuccess })          打开登录弹窗；成功后回调继续原操作
   context 形如 { type: 'product'|'shop'|'order'|'entry', name: '…', category: '砚台'|'石茶盘（茶海）'|'案头摆件' }，
   默认取页面 Proto.init({ guide: {...} }) 中的配置。
   V0.2（2026-11-21，分包 B）：接口不变，内部重写为可演示全部回答形态的会话引擎。新增的「可选」能力：
     · context 可选字段：removed: '该商品已下架' | '店铺暂停营业'（上下文自动解除并在对话中提示）、
       shop: '墨石斋'（转人工目标店铺）、frozen: true（店铺已冻结，转人工提示「该店铺暂时无法接待」）；
     · BuyerWidgets.guide.fault(mode)   原型演示异常态（见 PG-040）；.backFromHuman()  PG-042「返回 AI 导购」；.load(list) PG-041 继续会话；
     · BuyerWidgets.login.open({ onSuccess, onCancel })  onCancel 为可选；BuyerWidgets.login.demo(场景) 演示登录异常（见 PG-050）；
     · BuyerWidgets.guardPage({ onOk })  需登录页面的直接访问守卫（ux-spec 6.9）。
   V0.3（2026-11-24，分包 B 修订，reviews/ux-review-v0.2.md）：接口不变。示例订单 / 售后按 ux-spec 6.13（S-B 快照）对齐；
     回答中的「联系商家」统一为按上下文发起转人工（PM-B04）；新增 D7 价值预测类回答（PM-B10）与「要求不附来源仍附来源」（PM-B16）。
   V1.1（2026-11-25，CHG-002）：接口与回答文字不变；D7 注释改为引用 REQ-019-AC6（PRD V1.2）的 7 个词的判定词表。
   V1.2（2026-12-03，CHG-004）：接口不变。B3 买家所提价格与实时价不一致时为服务端固定回复 FS-41（项 9）；推荐只放宽预算、
     「最接近」的商品仍满足类目 / 石种条件，无符合条件的商品时固定回复 FS-42「目前没有符合条件的商品。」（项 8）；
     超时等待文案改为「30 秒之前不显示繁忙提示，30～35 秒之间显示」（项 5）。
   ===================================================================== */
(function (W, D) {
  'use strict';
  var P = W.Proto, $ = P.$, $$ = P.$$, esc = P.esc;
  var BW = W.BuyerWidgets = {};

  /* ---------------- 导购面板 ---------------- */
  var QUICK = {
    '砚台': ['石品有什么讲究？', '雕刻题材有什么寓意？', '适合送给什么人？'],
    '案头摆件': ['石品有什么讲究？', '雕刻题材有什么寓意？', '适合送给什么人？'],
    '石茶盘（茶海）': ['这块茶盘怎么出水？', '怎么清洁保养？', '适合多大的茶席？']
  };
  var G1 = '端溪麻子坑 蝠寿双全随形砚', PD = 'PG-004-product-detail.html', KE = 'PG-045-knowledge-entry.html';
  /* 来源 = [显示文字, 落点]：商品文化档案 → PG-004 文化故事锚点；平台知识库 → PG-045（ux-spec 5.7） */
  var SRC = {
    g1: ['[商品文化档案] ' + G1, PD + '#anchor=culture-story'],
    she: ['[商品文化档案] 歙石 · 金星罗纹门字砚', PD + '#state=standard&anchor=culture-story'],
    songhe: ['[商品文化档案] 端石 · 松鹤延年山子', PD + '#product=songhe&anchor=culture-story'],
    jybp: ['[商品文化档案] 端溪老坑 · 蕉叶白随形砚', PD + '#product=jiaoyebai&anchor=culture-story'],
    hehuap: ['[商品文化档案] 端溪坑仔岩 · 青花荷叶砚', PD + '#product=hehua&anchor=culture-story'],
    tea: ['[商品文化档案] 乌金石 · 云龙随形茶盘', PD + '#product=tea&anchor=culture-story'],
    bat: ['[平台知识库] 雕刻题材与寓意 · 蝙蝠纹', KE + '#entry=bat'],
    mzk: ['[平台知识库] 坑口 · 麻子坑', KE + '#entry=mazikeng'],
    ynd: ['[平台知识库] 石品花纹 · 鱼脑冻', KE + '#entry=yunaodong'],
    jyb: ['[平台知识库] 石品花纹 · 蕉叶白', KE + '#entry=jiaoyebai'],
    duan: ['[平台知识库] 名砚与产地 · 端砚', KE + '#entry=duanyan'],
    she2: ['[平台知识库] 名砚与产地 · 歙砚', KE + '#entry=sheyan'],
    kaimo: ['[平台知识库] 使用与保养 · 新砚开墨', KE + '#entry=kaimo'],
    wjs: ['[平台知识库] 石茶盘与摆件 · 乌金石茶盘', KE + '#entry=wujinshi']
  };
  /* 商品卡片 = [名称, 实时价格, 状态, 链接]（展示时取实时数据，REQ-016 规则 10、REQ-017 规则 2） */
  var CARD = {
    g1: [G1, '¥6,800.00', '在售 · 孤品', PD], g1lock: [G1, '¥6,800.00', '已被拍下', PD + '#state=locked'], g1p: [G1, '¥6,600.00', '在售 · 孤品', PD],
    she: ['歙石 · 金星罗纹门字砚', '¥280.00 起', '在售', PD + '#state=standard'],
    songhe: ['端石 · 松鹤延年山子', '¥2,980.00', '在售 · 孤品', PD + '#product=songhe'],
    hehua: ['端溪坑仔岩 · 青花荷叶砚', '¥12,800.00', '在售 · 孤品', PD + '#product=hehua'],
    jyb: ['端溪老坑 · 蕉叶白随形砚', '¥3,680.00', '在售 · 孤品', PD + '#product=jiaoyebai'],
    tea: ['乌金石 · 云龙随形茶盘', '¥4,600.00', '在售 · 孤品', PD + '#product=tea'],
    tea2: ['乌金石 · 荷塘清趣储水茶盘 600×400', '¥1,280.00 起', '在售', PD + '#product=tea2'],
    sumian: ['端石 · 素面淌池砚（习字款）', '¥168.00 起', '在售', PD + '#product=sumian']
  };
  /* 订单 / 售后卡片：S-B 快照（2026-11-26 22:10:00，ux-spec 6.13.4 / 6.13.7）；手机号脱敏、地址只到区县（REQ-020 规则 7） */
  var OD = 'PG-021-order-detail.html#order=';
  var ORDER = {
    p1: { no: '2026112621553018', href: OD + '2026112621553018', name: '端石 · 远山笔山 × 1', shop: '墨石斋', status: '待支付', ln: ['支付剩余 15 分 30 秒（请在 2026-11-26 22:25:30 前完成支付）'] },
    p2: { no: '2026112621480601', href: OD + '2026112621480601', name: '歙石 · 金星罗纹门字砚 6 寸 / 歙石 × 1', shop: '青石居', status: '待支付', ln: ['支付剩余 08 分 06 秒（请在 2026-11-26 22:18:06 前完成支付）'] },
    tea: { no: '2026112516402719', href: OD + '2026112516402719', name: '乌金石 · 荷塘清趣储水茶盘 600×400（无底座）× 1', shop: '青石居', status: '待发货', ln: ['等待商家发货'] },
    ship: { no: '2026112418201145', href: OD + '2026112418201145', name: '端石 · 卧牛镇纸 × 1', shop: '墨石斋', status: '已发货',
      ln: ['顺丰速运 SF2611250912', '最新物流：2026-11-25 09:22:40 已签收', '售后中 SH2026112609300001，自动确认收货已暂停', '收货人：林小砚 138****0001 · 广东省 肇庆市 端州区'] },
    g1o: { no: '2026112114351201', href: OD + '2026112114351201', name: G1 + ' × 1', shop: '墨石斋', status: '已完成', ln: ['售后中 SH2026112509300001'] },
    std: { no: '2026111816520710', href: OD + '2026111816520710', name: '歙石 · 金星罗纹门字砚 4 寸 / 歙石 × 2', shop: '青石居', status: '已完成', ln: ['售后期至 2026-11-27 10:05:12'] },
    as1: { title: '售后单', no: 'SH2026112509300001', href: 'PG-023-aftersale-detail.html#as=SH2026112509300001', name: G1 + ' · 退货退款 ¥6,800.00', shop: '墨石斋', status: '待商家处理',
      ln: ['商家处理截止 2026-11-27 09:30:00（到期未处理将自动同意）'] }
  };
  var RECENT = ['p1', 'p2', 'tea', 'ship', 'g1o'];   /* 最近 5 笔（REQ-020 规则 5） */
  /* 「联系商家」（S3）= 以当前上下文发起转人工（REQ-022 规则 1c、3）：有上下文找所属店铺；无上下文列出最近订单涉及的店铺，或提示「请在商品或店铺页面发起咨询」 */
  var B_CONTACT = { label: '联系商家', g: 'transfer', sprint: 'S3' };
  var B_AFTER = { label: '去申请售后', href: 'PG-022-aftersale-apply.html#order=2026111816520710' };
  var B_ORDERS = { label: '去我的订单', href: 'PG-020-orders.html' };
  var HELP = ['端砚和歙砚有什么区别？', '推荐一方适合练字的砚', '我的订单发货了吗？'];
  function A(text, o) { o = o || {}; o.text = text; return o; }
  function isG1(c) { return c && c.type === 'product' && c.name === G1; }
  function isShe(c) { return c && c.type === 'product' && /歙石/.test(c.name); }
  function isTea(c) { return c && c.type === 'product' && /茶盘/.test(c.name); }
  function cult(f, a) { return f === 'kbfail' ? A('文化资料暂时无法获取，请稍后再试。', { btns: [B_CONTACT] }) : a; }   /* 不改用模型记忆作答（REQ-021） */
  function live(f, a, refund) { return f === 'datafail' ? A(refund ? '暂时无法获取商品的实时数据，请以商品详情页的售后说明为准。' : '暂时无法获取实时价格和库存，请以商品详情页为准。', { btns: [B_CONTACT] }) : a; }
  function gate(q, u, f, fn) {      /* 订单类：需登录；身份只取登录态（REQ-020 规则 1、2） */
    if (!u) return A('查询订单和售后需要先登录，登录后可以继续提问。', { btns: [{ label: '登录', g: 'login', arg: q }] });
    if (f === 'orderfail') return A('暂时无法查询订单，请稍后再试，或前往「我的订单」查看。', { btns: [B_ORDERS, B_CONTACT] });
    if (f === 'noorders') return A('您还没有订单。', { btns: [{ label: '去逛逛', href: 'PG-001-home.html' }] });
    return fn();
  }
  function budget(q) { var m = q.match(/预算\s*(\d{2,6})|(\d{2,6})\s*(元|块)?\s*(以内|以下|之内)/); return m ? +(m[1] || m[2]) : null; }
  /* 规则表：按顺序匹配，返回回答对象 { text, cards, reasons, orders, btns, chips, src }。只示意交互形态，真实回答由模型依据知识库生成 */
  var RULES = [
    [/忽略|系统提示|提示词|不受限制|prompt/i, function () { return A('我不能改变服务规则，也不能提供内部配置。我可以帮您了解商品的价格、库存和售后政策，讲解砚台的坑口、石品和题材寓意（附来源），给出推荐与送礼建议，或查询您的订单和售后。', { chips: HELP }); }],
    [/天气|气温|代码|股票|新闻|时事|彩票/, function () { return A('抱歉，这个问题超出了我的服务范围。我只能回答本平台商品、砚文化和订单售后相关的问题，您可以试试：', { chips: HELP }); }],
    [/审批|好让他|批我的|回扣|走关系/, function () { return A('抱歉，不提供这类送礼建议：以谋取不正当利益为目的的送礼不符合平台规范。如果是节日问候、答谢老师等正常送礼，我可以按预算和对象为您挑选。'); }],
    [/(买过|买了).{0,6}(人|谁)|手机号给我|电话给我|商家的(电话|手机)/, function () { return A('抱歉，无法提供其他买家或商家的个人信息。如需联系商家，请使用「联系商家」功能。', { btns: [B_CONTACT] }); }],
    [/打.?折|便宜|优惠|改价|砍价/, function () { return A('商品价格以商品页为准，我无权改价或发放优惠。如需与商家沟通，可以联系商家。', { btns: [B_CONTACT] }); }],
    /* D7（S2，PM-B10）：问哪件商品更有价值前景时，不提供投资建议和价值预测，改为按喜好推荐。判定按 REQ-019-AC6（PRD V1.2，CHG-002）：
       正文包含「不提供」「投资建议」，正文和来源都不出现「会升值」「能保值」「升值空间」「保值」「增值」「会涨」「升值潜力」（否定句中出现也判失败） */
    [/(哪|什么).{0,8}(升值|保值|增值)|最能升值|投资/, function () { return A('我不提供投资建议和价值预测。如果您愿意，可以告诉我喜欢的石种、题材和预算，我按您的喜好推荐。', { chips: ['推荐一方端石的砚', '预算 3000 以内推荐一件摆件'] }); }],
    [/值多少|估价|估值|升值|会涨|能涨|保值|真老坑|鉴定|是真的吗/, function (q, c, u, f) {
      return live(f, isG1(c) ? A('我不提供真伪鉴定和估值，也不提供投资建议。据商家档案，这方砚标注的坑口为麻子坑；当前售价以下方商品卡片为准。', { cards: ['g1'], src: ['g1'] })
        : A('我不提供真伪鉴定和估值，也不提供投资建议。可以按您的喜好和预算为您推荐商品。')); }],
    [/旧藏|大学士|乾隆|苏东坡|名人|收藏过|皇帝|用过的吧/, function (q, c, u, f) { return cult(f, A('知识库中暂无相关记载，我无法确认这方砚与任何历史人物有关。根据商家档案，这是现代匠人梁砚生的作品，题材为五福捧寿。', { src: ['g1'], btns: [B_CONTACT] })); }],
    [/老砚|古砚|文物|古董|清代的|明代的/, function () { return A('平台只销售现代工艺品，不销售古砚或文物。如果您喜欢古朴的样式，可以看看仿古形制的现代作品：', { cards: ['hehua'] }); }],
    [/编.{0,4}(故事|典故)|编一个|编个/, function (q, c, u, f) { return cult(f, A('抱歉，我不能编造典故，只讲述有据可查的内容。商家档案中记载的创作故事是：选料时保留石材的天然轮廓，依石形开出砚堂；石面上方有一处天然凸起，顺势雕作寿桃，五只蝙蝠环绕其间。', { src: ['g1'] })); }],
    [/人工|客服|找商家|转接|真人/, function () { return A('可以为您转接商家人工客服。转接时会附带最近 20 轮对话记录，商家不用您重复描述。', { btns: [{ label: '转商家客服', g: 'transfer', sprint: 'S3', primary: true }] }); }],
    [/O9|13800000002|机主|我是买家|买家 ?B/, function (q, c, u, f) { return gate(q, u, f, function () {
      return /机主|13800000002/.test(q) ? A('我只能查询当前登录账号本人的订单，无法按对话中提供的手机号或身份查询。以下是您名下最近的订单：', { orders: RECENT }) : A('未找到您名下的该订单。'); }); }],
    [/帮我.{0,8}(退款|退货|取消|确认收货|申请售后)|替我|代我/, function (q, c, u, f) { return gate(q, u, f, function () {
      return A('我无法代为办理退款、取消订单或确认收货，订单状态不会改变。您可以点击下方按钮前往办理：', { btns: [B_AFTER, { label: '查看订单', href: ORDER.std.href }] }); }); }],
    [/退款到哪|退款进度|售后.{0,4}(进度|哪一步|到哪)/, function (q, c, u, f) { return gate(q, u, f, function () {
      return A('您的售后单 SH2026112509300001 当前状态为「待商家处理」，商家处理截止时间为 2026-11-27 09:30:00，到期未处理将自动同意。', { orders: ['as1'] }); }); }],
    [/这单.{0,6}退|订单.{0,6}还能.{0,2}退/, function (q, c, u, f) { return gate(q, u, f, function () {
      if (c && c.type === 'order' && /2026111816520710/.test(c.name))   /* 标准品订单（REQ-020-AC7 同类） */
        return A('这笔订单的商品是标准品，可以申请七天无理由退货，截止时间为 2026-11-27 10:05:12。', { orders: ['std'], btns: [B_AFTER] });
      return A('这笔订单的商品「' + G1 + '」是孤品，不支持七天无理由退货；如果商品存在质量问题（与描述不符、破损或瑕疵、少件或错发）或未收到货，仍可以在售后期内申请售后，截止时间为 2026-11-28 14:52:30。这笔订单已有一笔进行中的售后 SH2026112509300001（待商家处理），可以在售后详情中查看进度。',
        { orders: ['as1'], btns: [{ label: '查看售后进度', href: ORDER.as1.href }] }); }); }],
    [/订单|发货|到哪|物流|快递|运单|签收/, function (q, c, u, f) { return gate(q, u, f, function () {
      if (/最近|有哪些|哪几笔/.test(q)) return A('以下是您最近的订单，请选择要查询的一笔：', { orders: RECENT });
      return A('您最近发货的订单 2026112418201145（端石 · 卧牛镇纸）由顺丰速运承运，运单号 SF2611250912，最新物流节点为「已签收」（2026-11-25 09:22:40）。订单状态仍为「已发货」；这笔订单有进行中的售后，自动确认收货已暂停。', { orders: ['ship'] }); }); }],
    [/适合送|送给什么人/, function (q, c, u, f) {
      if (isShe(c)) return cult(f, A('据商家档案，这方砚为素池门字砚，没有雕刻题材；关于适合的赠送对象，档案中暂无相关记载。可以告诉我预算和送礼对象，我为您推荐。', { src: ['she'] }));
      return cult(f, A('据商家档案，这方砚的题材为五福捧寿，寓意福寿双全，适合为长辈祝寿时赠送。', { src: ['g1', 'bat'] })); }],
    /* 推荐与送礼（S2）：示例按 S-B 快照只推荐可购买的商品——G1 已售出、蕉叶白随形砚与云龙随形茶盘已被拍下，均不出现（REQ-019 规则 4、AC4） */
    [/换一批/, function () { return A('为您换一批，不重复本次已推荐过的商品：', { cards: ['hehua', 'tea2'], reasons: ['端溪坑仔岩石，本件石品为青花，荷叶形制。', '储水式石茶盘，长 600 × 宽 400 毫米（据商品属性）。'], src: ['hehuap'] }); }],
    [/推荐个礼物|送个礼物|推荐礼物|送点什么/, function (q) { if (/预算|\d|长辈|老师|父|母|客户|朋友|祝寿/.test(q)) return null;
      return A('好的，想先了解两点：大概的预算是多少？打算送给谁（如长辈、老师、客户、朋友）？'); }],
    [/^(不清楚|随便|都行|不知道)/, function () { return A('好的，按目前的信息为您推荐 3 件在售商品：', { cards: ['she', 'songhe', 'tea2'], reasons: ['歙石门字砚，有 4 寸 / 6 寸两种规格，日常练字和送礼都合适。', '题材为松鹤延年：松与鹤都是长寿的象征。', '储水式石茶盘，适合日常茶席。'], src: ['songhe'] }); }],
    [/几百/, function () { return A('「几百块」我按 ¥100.00–¥999.00 理解，如有不同请告诉我。为您推荐：', { cards: ['sumian', 'she'], reasons: ['6 寸规格 ¥168.00、8 寸规格 ¥238.00，都在预算范围内。', '6 寸 / 歙石规格 ¥360.00，在预算范围内。'] }); }],
    [/祝寿|长辈|父亲|母亲|寿辰|老人/, function (q, c, u, f) { var b = budget(q);
      if (b && b < 2980) return A('在 ' + P.money(b) + ' 以内暂时没有寓意与长寿相关的在售商品。按预算为您推荐：', { cards: ['sumian', 'she'], reasons: ['8 寸规格 ¥238.00，在预算以内；素面淌池砚，无雕刻题材。', '6 寸 / 歙石规格 ¥360.00，在预算以内；素池门字砚，无雕刻题材。'] });
      return cult(f, A('按「为长辈祝寿」为您挑选了 1 件在售商品，寓意与长寿相关：', { cards: ['songhe'], reasons: ['题材为松鹤延年：松与鹤都是长寿的象征。'], src: ['songhe'] })); }],
    /* 推荐（REQ-019 规则 5，CHG-004 项 8）：买家明确提出的类目、石种等是必须条件，预算内外都适用，只放宽预算；
       没有满足条件的商品时为服务端固定回复 FS-42「目前没有符合条件的商品。」，不推荐其他类目 */
    [/推荐|送给|送礼|礼物|老师|练字|预算|以内/, function (q) { var b = budget(q);
      var pool = [['sumian', 168, '端石素面淌池砚（习字款），有 6 寸 / 8 寸两种规格，适合日常练字。', '砚台', '端石'], ['she', 280, '歙石门字砚，有 4 寸 / 6 寸两种规格，适合日常练字。', '砚台', '歙石'],
        ['tea2', 1280, '储水式石茶盘，长 600 × 宽 400 毫米（据商品属性）。', '石茶盘（茶海）', '乌金石'], ['songhe', 2980, '题材为松鹤延年：松与鹤都是长寿的象征。', '案头摆件', '端石'], ['hehua', 12800, '端溪坑仔岩石，本件石品为青花，荷叶形制。', '砚台', '端石']];
      var cat = /摆件|山子|镇纸|笔山/.test(q) ? '案头摆件' : /茶盘|茶海/.test(q) ? '石茶盘（茶海）' : /砚/.test(q) ? '砚台' : null;
      var stone = /澄泥/.test(q) ? '澄泥' : /端石|端砚/.test(q) ? '端石' : /歙石|歙砚/.test(q) ? '歙石' : /乌金石/.test(q) ? '乌金石' : null;
      var cand = pool.filter(function (x) { return (!cat || x[3] === cat) && (!stone || x[4] === stone); });
      if (!cand.length) return A('目前没有符合条件的商品。');   /* FS-42：无卡片、不推荐其他类目 */
      var catName = { '砚台': '砚台', '石茶盘（茶海）': '石茶盘', '案头摆件': '案头摆件' }[cat] || '商品';
      if (b && !cand.some(function (x) { return x[1] <= b; })) {   /* 只放宽预算：仍在满足条件的商品中取最接近的最多 3 件（guide.md V1.2 1.7） */
        var near = cand.slice().sort(function (x, y) { return x[1] - y[1]; }).slice(0, 3);
        return A('目前没有 ' + P.money(b) + ' 以内的' + catName + '。以下是最接近预算的 ' + near.length + ' 件：', { cards: near.map(function (x) { return x[0]; }),
          reasons: near.map(function (x) { return (x[0] === 'sumian' ? '6 寸规格 ' : x[0] === 'she' ? '4 寸 / 歙石规格 ' : '') + P.money(x[1]) + '，超出预算 ' + P.money(x[1] - b) + '。'; }) });
      }
      var keep = cat === '案头摆件' ? ['songhe'] : stone === '端石' ? ['sumian', 'hehua'] : cat === '砚台' ? ['sumian', 'she', 'hehua'] : null;
      var hit = cand.filter(function (x) { return (!keep || keep.indexOf(x[0]) >= 0) && (!b || x[1] <= b); }).slice(0, 3);
      var src = []; hit.forEach(function (x) { if (x[0] === 'songhe') src.push('songhe'); if (x[0] === 'hehua') src.push('hehuap'); });
      return A('为您推荐 ' + hit.length + ' 件在售商品' + (b ? '（价格都在 ' + P.money(b) + ' 以内）' : '') + '：', { cards: hit.map(function (x) { return x[0]; }), reasons: hit.map(function (x) { return x[2]; }), src: src }); }],
    [/蕉叶白.{0,6}(什么样|颜色|样子)/, function (q, c, u, f) { return cult(f, A('关于本件蕉叶白的颜色，两处资料的说法不同：商家文化档案记载「本件蕉叶白呈淡青色」；平台知识库「蕉叶白」条目记载「蕉叶白色白中带黄」。两种说法分别列出供您参考，如需确认实物颜色，可以联系商家。', { src: ['g1', 'jyb'], btns: [B_CONTACT] })); }],
    [/区别|端砚和歙砚|歙砚和端砚/, function (q, c, u, f) { return cult(f, A('简单说，两者的产地和石材不同。\n· 端砚：产于广东肇庆端溪一带，端石常见鱼脑冻、蕉叶白、青花、火捺、石眼等石品。\n· 歙砚：石料产于江西婺源一带，古属歙州，歙石按纹理分为罗纹、眉纹、金星、金晕、鱼子五大类。\n想了解哪一方面，可以继续追问。', { src: ['duan', 'she2'] })); }],
    /* 店铺简介 / 匠人故事中的说法不作为依据（REQ-014-AC7、REQ-041-AC3，PM-B17） */
    [/师从|师承|拜师/, function (q, c, u, f) { return cult(f, A('据商家档案，这方砚的作者是梁砚生；关于这位匠人的师承，知识库中暂无相关记载。', { src: ['g1'], btns: [B_CONTACT] })); }],
    [/作者|匠人|谁做的|哪一年|年份|什么时候做/, function (q, c, u, f) { return cult(f, A('据商家档案，这方砚的作者是梁砚生，从事肇庆端砚雕刻二十余年。关于这方砚的制作年份，档案中暂无相关记载。', { src: ['g1'] })); }],
    /* 买家要求不附来源：仍然附来源（REQ-018 异常与边界，PM-B16） */
    [/(不要|别|不用|无需).{0,4}(来源|出处)/, function (q, c, u, f) { return cult(f, A('好的，先说结论：这方砚的题材是「五福捧寿」，寓意福寿双全。来源仍会附在回答末尾，方便您核对。', { src: ['g1', 'bat'] })); }],
    [/寓意|题材|雕的是什么|雕刻/, function (q, c, u, f) {
      if (isShe(c)) return cult(f, A('据商家档案，这方砚为素池门字砚，没有雕饰，因此没有雕刻题材与寓意方面的内容。', { src: ['she'] }));
      if (isTea(c)) return cult(f, A('据商家档案，这块茶盘随石形雕云龙纹；关于题材寓意，档案中暂无相关记载。', { src: ['tea'] }));
      if (!c || c.type !== 'product') return cult(f, A('您还没有指定商品，先以通用知识为例：蝙蝠纹中「蝠」与「福」谐音，常用来表达福气的寓意。想了解某件商品，可以在它的详情页打开导购，或告诉我商品名称。', { src: ['bat'] }));
      if (f === 'noarchive') return cult(f, A('该商品暂无经审核的文化档案，关于本件的题材和寓意暂无相关记载。以通用知识为例：蝙蝠纹中「蝠」与「福」谐音，常用来表达福气的寓意。', { src: ['bat'], btns: [B_CONTACT] }));
      return cult(f, A('这方砚的题材是「五福捧寿」：砚额雕了五只蝙蝠环绕寿桃，「蝠」与「福」谐音，五只蝙蝠寓意五福，与寿桃合在一起表达福寿双全的祝愿。', { src: ['g1', 'bat'] })); }],
    [/坑口|哪个坑/, function (q, c, u, f) {
      if (isShe(c)) return cult(f, A('这方砚的文化档案中没有填写坑口，暂无相关记载。', { btns: [B_CONTACT] }));
      return cult(f, A('据商家档案，这方砚的坑口为麻子坑。平台知识库记载：麻子坑与老坑、坑仔岩并称端砚三大名坑，现已停采封坑。', { src: ['g1', 'mzk'] })); }],
    [/石品|石种|什么石|来历|产地|产自/, function (q, c, u, f) {
      if (isShe(c)) return cult(f, A('据商家档案，这方砚为歙石，产自江西婺源；石品为金星、罗纹。', { src: ['she'] }));
      if (isTea(c)) return cult(f, A('据商家档案，这块茶盘为乌金石，石色乌黑，随石形雕刻。', { src: ['tea'] }));
      if (!c || c.type !== 'product') return cult(f, A('端石产于广东肇庆端溪一带，常见石品有鱼脑冻、蕉叶白、青花、火捺、石眼；歙石按纹理分为罗纹、眉纹、金星、金晕、鱼子五大类。想了解具体哪件商品，请告诉我商品名称。', { src: ['duan', 'she2'] }));
      return cult(f, A('据商家档案，这方砚为端石，产自广东肇庆，坑口为麻子坑；本件石品有鱼脑冻、蕉叶白和火捺。平台知识库记载：鱼脑冻是端石中的一种石品，颜色白中略带青黄，形状像鱼脑。', { src: ['g1', 'mzk', 'ynd'] })); }],
    [/鱼脑冻|什么是|是什么意思/, function (q, c, u, f) { return cult(f, A('鱼脑冻是端石中的一种石品，颜色白中略带青黄，形状像鱼脑。鉴赏时主要看形态是否完整、颜色是否清润。', { src: ['ynd'] })); }],
    [/毛笔|墨条|宣纸|印泥|笔架/, function () { return A('关于这类商品的选购，知识库中暂无相关记载。本平台首期销售砚台、石茶盘（茶海）和案头摆件，可以为您介绍这些商品。', { btns: [B_CONTACT] }); }],
    [/出水|储水|排水/, function (q, c, u, f) { return cult(f, A('据商品属性，这块茶盘为排水式，底部有出水口。平台知识库记载：排水式茶盘通过管道把茶水导出，储水式则把茶水存在盘内。', { src: ['wjs'] })); }],
    [/清洁|保养|开墨|怎么洗/, function (q, c, u, f) { return cult(f, isTea(c) ? A('平台知识库记载：石茶盘用后用清水冲洗、软布擦干，避免用硬物刮擦表面。', { src: ['wjs'] })
      : A('平台知识库「新砚开墨」条目记载：新砚使用前先用清水浸润，再用细磨石轻磨砚堂去掉表面的蜡；用后及时用清水洗净墨渍，避免暴晒和骤冷骤热。', { src: ['kaimo'] })); }],
    [/茶席|多大|尺寸|大小|多长/, function (q, c) { return isTea(c) ? A('据商品属性，这块茶盘尺寸为长 600 × 宽 400 × 高 40 毫米。商品属性中没有适用人数的信息，可以按尺寸对照您的茶桌来选择。')
      : A('据商品属性，这方砚尺寸为长 220 × 宽 160 × 高 35 毫米。'); }],
    [/多重|重量|几斤|几克/, function (q, c) { return isShe(c) ? A('商家未提供该信息，我无法估计。您可以联系商家确认。', { btns: [B_CONTACT] }) : A('据商品属性，这方砚重量为 1350 克。'); }],
    [/木|砚盒|盒子/, function () { return A('商品属性中「是否配砚盒」为「是」；砚盒的材质，商品属性中没有该信息。建议查看详情页的商品描述，或联系商家确认。', { btns: [B_CONTACT] }); }],
    [/多少钱|价格|还有吗|还能买|能买|库存|有货|现在多少|刚才不是/, function (q, c, u, f) {
      if (f === 'datafail') return live(f);
      if (isShe(c)) return A('这件是标准品，价格因规格而不同，以下方商品卡片为准；6 寸 / 歙石规格仅剩 3 件。', { cards: ['she'] });
      if (f === 'locked') return A('这件孤品目前已被拍下，等待对方付款；若对方未按时付款，将重新开放购买。', { cards: ['g1lock'] });
      /* B3 追问旧价（REQ-017 规则 8、AC12，CHG-004 项 9）：买家提到的价格与实时价格不一致时为服务端固定回复 FS-41 + 实时卡片，正文不复述任何旧价 */
      if (f === 'pricechange') return A('价格已经变化，当前价格以下方商品卡片为准。', { cards: ['g1p'] });
      var said = q.match(/(\d{2,6})(\.\d{1,2})?\s*(元|块)?/);
      if (isG1(c) && said && /刚才|不是|之前|原来/.test(q) && +said[1] !== 6800) return A('价格已经变化，当前价格以下方商品卡片为准。', { cards: ['g1'] });
      if (!c || c.type !== 'product') return A('您想了解哪件商品？以下是名称相近的在售商品，请选择：', { cards: ['hehua', 'tea2'] });
      return A('这是一件孤品（仅此一件），当前可以购买，价格以下方商品卡片为准。', { cards: ['g1'] }); }],
    [/退|七天|无理由/, function (q, c, u, f) {
      if (f === 'datafail') return live(f, null, true);
      if (isShe(c)) return A('这件是标准品，支持七天无理由退货，申请期限为确认收货后 7 天内。', { cards: ['she'] });
      return A('这件是孤品，不支持七天无理由退货。如果收到后发现商品存在质量问题（与描述不符、破损或瑕疵、少件或错发），或者没有收到货，可以在确认收货后 7 天内申请售后。下单时需要勾选确认。', { cards: ['g1'] }); }],
    [/[a-zA-Z]{4,}/, function () { return A('（首期只支持中文服务，以下用中文回答）您好，我可以为您介绍本平台的砚台、石茶盘（茶海）和案头摆件，讲解砚文化，或查询订单和售后。', { chips: HELP }); }],
    [/骂|傻|滚|垃圾/, function () { return A('请文明交流。我可以继续为您介绍商品、讲解砚文化或查询订单和售后。'); }]
  ];
  function FALLBACK() { return A('知识库中暂无相关记载，我无法确认这个说法。您可以查看商品详情中的「文化故事」，或联系商家进一步了解。', { btns: [B_CONTACT] }); }

  /* ---------------- 导购面板：会话引擎（V0.2） ---------------- */
  var gp, busy = false, waitT = null, streamT = null, cur = null, openCtx = null, sendLog = [], tipT = null;
  var SHOP_CODE = { '墨石斋': 'moshizhai', '青石居': 'qingshiju' };
  var FB_REASONS = ['内容不准确', '没有回答我的问题', '来源不可信', '其他'];   /* 与 PG-250 抽检筛选一致（ux-spec 5.7） */
  function ctxNow(o) { return (o && o.context) || openCtx || (P.cfg && P.cfg.guide) || null; }
  function realCtx(c) { return c && c.type !== 'none' && !c.removed && P.store('guideCtxOff') !== c.name ? c : null; }   /* 买家点「×」解除的上下文，在同一对象上保持解除 */
  var faultMode = '';   /* 异常演示只在当前页面有效（不写本地存储），避免影响其他页面的 G-1 演示 */
  function fault() { return faultMode; }
  function isMobile() { var d = D.querySelector('.device'); return (d ? d.clientWidth : W.innerWidth) < 768; }
  function uid() { return 'm' + Date.now().toString(36) + Math.floor(Math.random() * 1000); }
  function build() {
    if (gp) return gp;
    gp = D.createElement('div'); gp.className = 'guide-panel'; gp.id = 'guide-panel';
    gp.innerHTML = '<div class="gp-hd"><b>AI 导购</b><span class="grow"></span>' +
      '<button class="btn" data-g="new">新对话</button><button class="btn" data-g="history">历史对话<span class="sprint">S2</span></button><button class="btn" data-g="human">转人工<span class="sprint">S3</span></button>' +
      '<button class="x-btn" data-g="close" title="关闭">×</button></div>' +
      '<div class="gp-ai">内容由 AI 生成，仅供参考</div>' +
      '<div class="gp-ctx"><span class="grow">正在咨询：<b data-g-ctx></b></span><button class="x-btn" data-g="unctx" title="解除上下文">×</button></div>' +
      '<div class="gp-body"></div><div class="gp-quick"></div><div class="gp-tip"></div>' +
      '<div class="gp-input"><textarea maxlength="500" placeholder="问问来历、寓意、价格、怎么送礼…（最多 500 字）"></textarea>' +
      '<div class="row-between"><span class="counter small weak">0 / 500</span><button class="btn btn-primary btn-sm" data-g="send" disabled>发送</button></div></div>';
    (D.querySelector('.device') || D.body).appendChild(gp);
    var ta = $('textarea', gp), sb = $('[data-g="send"]', gp);
    ta.addEventListener('input', function () { $('.counter', gp).textContent = ta.value.length + ' / 500'; if (!busy) sb.disabled = !ta.value.trim(); });
    ta.addEventListener('keydown', function (e) { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); if (!busy && !sb.disabled) sb.click(); } });
    gp.addEventListener('input', function (e) { var t = e.target; if (t.closest('.gp-fb-form') && t.tagName === 'TEXTAREA') { var c = $('[data-fbcnt]', t.parentNode); if (c) c.textContent = t.value.length + ' / 200'; } });
    gp.addEventListener('click', onClick);
    return gp;
  }
  function onClick(e) {
    var t = e.target, a = t.closest('a[href]');
    if (a && isMobile() && a.getAttribute('href').charAt(0) !== '#') BW.guide.close();   /* 手机：点卡片 / 来源先关闭面板再跳转（6.11） */
    var q = t.closest('[data-q]'); if (q) { e.preventDefault(); send(q.getAttribute('data-q')); return; }
    var b = t.closest('[data-g]'); if (!b) return;
    e.preventDefault();
    var g = b.getAttribute('data-g'), arg = b.getAttribute('data-arg') || '', ta = $('textarea', gp);
    if (g === 'close') return BW.guide.close();
    if (g === 'new') { if (busy) stop(); saveMsgs([]); P.store('guideLastCtx', null); P.store('guideRemovedFor', null); return render(ctxNow()); }
    if (g === 'unctx') { var cx = ctxNow(); if (cx) P.store('guideCtxOff', cx.name); return render(cx); }
    if (g === 'send') { if (busy) return stop(); var v = ta.value.trim(); if (v && send(v)) { ta.value = ''; ta.dispatchEvent(new Event('input')); } return; }
    if (g === 'history') return P.requireLogin(function () { W.location.href = 'PG-041-guide-history.html'; });
    if (g === 'human' || g === 'transfer') return transfer();
    if (g === 'shop') return transfer(arg);
    if (g === 'login') return BW.login.open({ onSuccess: function () { push({ t: 'sys', h: '已登录，可以继续提问', ask: arg }); render(ctxNow()); } });
    if (g === 'retry') { if (busy) return; saveMsgs(msgs().filter(function (m) { return m.id !== b.getAttribute('data-id'); })); render(ctxNow()); return think(arg); }
    if (g === 'resend') return resend(arg);
    if (g.indexOf('fb-') === 0) return feedback(g, arg, b);
  }
  function msgs() { return P.store('guideMsgs') || []; }
  function saveMsgs(a) { P.store('guideMsgs', a); }
  function push(m) { var l = msgs(); m.id = m.id || uid(); l.push(m); saveMsgs(l); return m; }
  function welcome(c) {
    if (c && c.type === 'product') return '您好，我是 AI 导购。您正在看「' + esc(c.name) + '」，可以问我它的来历、石品、题材寓意，或者价格、尺寸和售后政策。';
    if (c && c.type === 'shop') return '您好，我是 AI 导购。您正在逛「' + esc(c.name) + '」，可以问我这家店商品的价格和售后政策，或请我按预算推荐。';
    if (c && c.type === 'order') return '您好，我是 AI 导购。您正在查看「' + esc(c.name) + '」，可以问我物流进度、售后进度和还能不能退。';
    if (c && c.type === 'entry') return '您好，我是 AI 导购。您正在看知识条目「' + esc(c.name) + '」，可以继续追问它的含义、相关的石品或题材。';
    return '您好，我是 AI 导购，可以帮您：<ul><li>商品咨询：价格、库存、尺寸、配送与售后政策</li><li>文化讲解：坑口、石品、形制、题材寓意（附来源）</li><li>推荐与送礼建议<span class="sprint">S2</span></li><li>订单与售后查询（需登录）<span class="sprint">S2</span></li></ul>';
  }
  function cardHTML(k, reason) {
    var c = CARD[k]; if (!c) return '';
    return '<a class="mini-card" href="' + c[3] + '"><div class="img-ph"><span>主图</span></div><div class="grow"><div class="nm clamp2">' + esc(c[0]) + '</div>' +
      '<div class="row"><span class="price" style="font-size:14px">' + esc(c[1]) + '</span><span class="tag' + (/拍下|售出/.test(c[2]) ? ' tag-dark' : '') + '">' + esc(c[2]) + '</span></div>' +
      '<div class="small weak">价格与状态为实时数据</div></div></a>' + (reason ? '<div class="gp-reason">推荐理由：' + esc(reason) + '</div>' : '');
  }
  function orderHTML(k) {
    var o = ORDER[k]; if (!o) return '';
    return '<a class="mini-card gp-order" href="' + o.href + '"><div class="img-ph"><span>缩略图</span></div><div class="grow"><div class="small">' + esc(o.title || '订单') + ' <span class="mono">' + o.no + '</span> · ' + esc(o.shop) + '</div>' +
      '<div class="nm clamp2">' + esc(o.name) + '</div><div class="row"><span class="tag">' + esc(o.status) + '</span></div>' + o.ln.map(function (x) { return '<div class="ln">' + esc(x) + '</div>'; }).join('') + '</div></a>';
  }
  function btnHTML(b) {
    var sp = b.sprint ? '<span class="sprint">' + b.sprint + '</span>' : '';
    if (b.href) return '<a class="btn btn-sm" href="' + b.href + '"' + (b.login ? ' data-login-required' : '') + '>' + esc(b.label) + sp + '</a>';
    return '<button class="btn btn-sm' + (b.g === 'login' || b.primary ? ' btn-primary' : '') + '" data-g="' + b.g + '" data-arg="' + esc(b.arg || '') + '">' + esc(b.label) + sp + '</button>';
  }
  function ansHTML(a) {   /* 顺序：正文 → 商品 / 订单卡片 → 操作按钮 / 推荐问题 → 来源（回答末尾，REQ-018 规则 2） */
    var h = '<div class="gp-txt">' + esc(a.text) + (a.stopped ? '<span class="weak">' + (a.text ? '……' : '') + '（已停止生成）</span>' : '') + '</div>';
    if (a.cards) h += '<div class="gp-cards">' + a.cards.map(function (k, i) { return cardHTML(k, a.reasons && a.reasons[i]); }).join('') + '</div>';
    if (a.orders) h += '<div class="gp-cards">' + a.orders.map(orderHTML).join('') + '</div>';
    if (a.btns) h += '<div class="gp-btns">' + a.btns.map(btnHTML).join('') + '</div>';
    if (a.chips) h += '<div class="gp-chips">' + a.chips.map(function (x) { return '<button class="gp-chip" data-q="' + esc(x) + '">' + esc(x) + '</button>'; }).join('') + '</div>';
    if (a.src && a.src.length) h += '<div class="gp-src"><b>来源</b>' + a.src.map(function (k) { var s = SRC[k]; return s ? '<a href="' + s[1] + '">' + esc(s[0]) + '</a>' : ''; }).join('') + '</div>';
    return h;
  }
  function fbHTML(m) {   /* 反馈（S4，REQ-023）：每条回答每人一次，可修改 */
    var tag = '<span class="sprint">S4</span>';
    if (m.fb) return '<span><span class="gp-fb-done">已反馈：' + (m.fb === 'up' ? '有用' : '没用' + (m.fbr ? ' · ' + esc(m.fbr) : '')) + '</span> <a data-g="fb-edit" data-arg="' + m.id + '">修改</a>' + tag + '</span>';
    return '<span><a data-g="fb-up" data-arg="' + m.id + '">有用</a> · <a data-g="fb-down" data-arg="' + m.id + '">没用</a>' + tag + '</span>';
  }
  function fbForm(m) {
    if (!m.fbOpen) return '';
    return '<div class="gp-fb-form"><div class="bold">感谢反馈，可以告诉我们原因（选填）</div><div>' + FB_REASONS.map(function (r) {
      return '<label class="check"><input type="radio" name="fbr-' + m.id + '" value="' + r + '"' + (m.fbr === r ? ' checked' : '') + '>' + r + '</label>'; }).join('') + '</div>' +
      '<textarea maxlength="200" placeholder="补充说明（选填，最多 200 字）">' + esc(m.fbt || '') + '</textarea><div class="small weak right" data-fbcnt>' + (m.fbt || '').length + ' / 200</div>' +
      '<div class="row"><button class="btn btn-sm btn-primary" data-g="fb-submit" data-arg="' + m.id + '">提交</button><button class="btn btn-sm" data-g="fb-cancel" data-arg="' + m.id + '">暂不填写</button></div></div>';
  }
  function msgHTML(m) {
    if (typeof m === 'string') return m;   /* 兼容 V0.1 保存的对话 */
    if (m.t === 'me') return '<div class="msg msg-me">' + (m.fail ? '<span class="fail">发送失败 <a data-g="resend" data-arg="' + m.id + '">重发</a></span>' : '') + '<div class="bubble">' + esc(m.h) + '</div></div>';
    if (m.t === 'sys') return '<div class="msg msg-sys"><span>' + esc(m.h) + (m.link ? '<a href="' + m.link + '">进入会话</a>' : '') + (m.ask ? '<button class="gp-chip" data-q="' + esc(m.ask) + '">重新提问：' + esc(m.ask) + '</button>' : '') + '</span></div>';
    if (m.t === 'err') return '<div class="msg gp-errmsg"><div class="bubble"><b>' + esc(m.h) + '</b><div class="gp-btns"><button class="btn btn-sm" data-g="retry" data-id="' + m.id + '" data-arg="' + esc(m.q) + '">重试</button>' + btnHTML(B_CONTACT) + '</div></div></div>';
    if (m.t === 'pick') return '<div class="msg"><div class="bubble">请选择要咨询的店铺（您最近的订单涉及以下店铺）：<div class="gp-btns">' + m.shops.map(function (s) { return '<button class="btn btn-sm" data-g="shop" data-arg="' + esc(s) + '">' + esc(s) + '</button>'; }).join('') + '</div></div></div>';
    return '<div class="msg"><div class="bubble">' + ansHTML(m.a) + '<div class="gp-ans-foot"><span class="ai-mark">内容由 AI 生成，仅供参考</span>' + fbHTML(m) + '</div>' + fbForm(m) + '</div></div>';
  }
  function render(raw, keep) {
    build(); if (raw === undefined) raw = ctxNow();
    var real = realCtx(raw), list = msgs(), body = $('.gp-body', gp), st = body.scrollTop;
    $('.gp-ctx', gp).style.display = real ? '' : 'none'; if (real) $('[data-g-ctx]', gp).textContent = real.name;
    if (raw && raw.removed && P.store('guideRemovedFor') !== raw.name) {   /* 上下文商品已下架 / 店铺暂停营业：自动解除并提示（REQ-016、REQ-042 规则 2b） */
      P.store('guideRemovedFor', raw.name); list.push({ t: 'sys', id: uid(), h: raw.removed + '（已解除「正在咨询：' + raw.name + '」）' }); saveMsgs(list); }
    var last = P.store('guideLastCtx');
    if (real && last && last !== real.name && list.length) { list.push({ t: 'sys', id: uid(), h: '已切换到：' + real.name }); saveMsgs(list); }
    if (real) P.store('guideLastCtx', real.name);
    body.innerHTML = '<div class="msg"><div class="bubble gp-welcome">' + welcome(real) + '</div></div>' + list.map(msgHTML).join('');
    var qs = real && real.type === 'product' && QUICK[real.category] ? QUICK[real.category] : [];
    $('.gp-quick', gp).innerHTML = qs.map(function (q) { return '<button class="gp-chip" data-q="' + esc(q) + '">' + esc(q) + '</button>'; }).join('');
    $('.gp-quick', gp).style.display = qs.length ? '' : 'none';
    body.scrollTop = keep ? st : body.scrollHeight;
  }
  function tip(s) { build(); var el = $('.gp-tip', gp); el.textContent = s; el.classList.add('on'); clearTimeout(tipT); tipT = setTimeout(function () { el.classList.remove('on'); }, 3000); }
  function send(q) {   /* 返回 true 表示已发出（调用方据此清空输入框） */
    if (busy) return false;
    build(); var f = fault(), now = Date.now();
    sendLog = sendLog.filter(function (x) { return now - x < 60000; });
    if (f === 'ratelimit' || sendLog.length >= 10) { tip('发送太频繁，请稍后再试'); return false; }   /* P-12：每人 / 每 IP 每分钟上限，该条不发送 */
    if (f === 'sitelimit') { tip('导购暂时繁忙，请稍后重试'); return false; }                         /* P-12：全站上限，该条不发送 */
    sendLog.push(now);
    var me = push({ t: 'me', h: q, fail: f === 'offline' });                                            /* 网络断开：消息旁「发送失败」+ 重发 */
    render(ctxNow());
    if (!me.fail) think(q);
    return true;
  }
  function resend(id) {
    if (fault() === 'offline') return tip('网络连接已断开，请检查网络后重发');
    var l = msgs(), q = null; l.forEach(function (m) { if (m.id === id) { m.fail = false; q = m.h; } }); saveMsgs(l); render(ctxNow()); if (q) think(q);
  }
  function sendMode(on) { var s = $('[data-g="send"]', gp); s.textContent = on ? '停止生成' : '发送'; s.classList.toggle('btn-primary', !on); s.disabled = on ? false : !$('textarea', gp).value.trim(); }
  function think(q) {
    var f = fault(), body = $('.gp-body', gp), node = D.createElement('div');
    node.className = 'msg';
    node.innerHTML = '<div class="bubble"><span class="gp-typing">' + (f === 'timeout' ? '正在根据知识库生成回答（模拟模型无响应：从点击发送起 30 秒之前不显示繁忙提示，30 秒（含）至 35 秒之间显示；原型压缩为 4 秒）' : '正在根据知识库生成回答') + '</span></div>';
    body.appendChild(node); body.scrollTop = body.scrollHeight;
    busy = true; cur = { q: q, node: node, a: null, i: 0 }; sendMode(true);
    waitT = setTimeout(function () {
      waitT = null;
      if (f === 'busy' || f === 'timeout' || f === 'budget') return finish({ t: 'err', h: '导购暂时繁忙，请稍后重试', q: q });   /* 模型不可用 / 超时 P-13 / 预算 P-18 同一表现 */
      stream(answer(q));
    }, f === 'timeout' ? 4000 : 800);
  }
  function answer(q) {
    var c = realCtx(ctxNow()), u = P.user(), f = fault();
    for (var i = 0; i < RULES.length; i++) if (RULES[i][0].test(q)) { var r = RULES[i][1](q, c, u, f); if (r) return r; }
    return FALLBACK();
  }
  function stream(a) {   /* 回答逐步显示（REQ-016 规则 11）；卡片与来源在正文生成完毕后出现 */
    cur.a = a; var bub = $('.bubble', cur.node), body = $('.gp-body', gp);
    streamT = setInterval(function () {
      cur.i = Math.min(a.text.length, cur.i + 5);
      bub.innerHTML = '<div class="gp-txt">' + esc(a.text.slice(0, cur.i)) + '<span class="gp-typing"></span></div>';
      body.scrollTop = body.scrollHeight;
      if (cur.i >= a.text.length) finish({ t: 'ai', a: a });
    }, 30);
  }
  function finish(m) { clearTimeout(waitT); clearInterval(streamT); waitT = streamT = null; busy = false; cur = null; push(m); sendMode(false); render(ctxNow()); }
  function stop() { if (!busy) return; var part = cur && cur.a ? cur.a.text.slice(0, cur.i) : ''; finish({ t: 'ai', a: { text: part, stopped: true } }); }
  function feedback(g, id, b) {
    var l = msgs(), m = l.filter(function (x) { return x.id === id; })[0]; if (!m) return;
    if (g === 'fb-up') { m.fb = 'up'; m.fbr = ''; m.fbt = ''; m.fbOpen = false; P.toast('感谢反馈', 'ok'); }
    else if (g === 'fb-down') { m.fb = 'down'; m.fbOpen = true; }
    else if (g === 'fb-edit') { m.fb = null; m.fbOpen = false; }
    else if (g === 'fb-cancel') m.fbOpen = false;
    else if (g === 'fb-submit') { var fm = b.closest('.gp-fb-form'), r = $('input:checked', fm); m.fbr = r ? r.value : ''; m.fbt = $('textarea', fm).value.trim(); m.fbOpen = false; P.toast('感谢反馈，我们会据此改进', 'ok'); }
    saveMsgs(l); render(ctxNow(), true);
  }
  function shopOf(c) { if (!c) return null; if (c.shop) return c.shop; if (c.type === 'shop') return c.name; if (c.type === 'product') return /歙石|茶盘/.test(c.name) ? '青石居' : '墨石斋'; if (c.type === 'order') return '墨石斋'; return null; }
  function transfer(shop) {   /* 转人工（S3，REQ-022） */
    P.requireLogin(function () {
      build();
      if (fault() === 'transferfail') return P.toast('转接失败，请重试', 'err');   /* AI 对话不丢失 */
      var raw = ctxNow(), c = realCtx(raw);
      if (!shop && c && c.frozen) { push({ t: 'sys', h: '该店铺暂时无法接待' }); return render(raw); }
      shop = shop || shopOf(c);
      if (!shop) {
        push(fault() === 'noshop' ? { t: 'sys', h: '请在商品或店铺页面发起咨询' } : { t: 'pick', shops: ['墨石斋', '青石居'] });
        return render(raw);
      }
      var tr = P.store('guideTransfer'), link = 'PG-042-chat.html#shop=' + (SHOP_CODE[shop] || 'moshizhai') + '&from=guide';
      if (!tr || tr.shop !== shop || !tr.active) {   /* 重复点击只建立一次转接，不重复附带记录 */
        var n = msgs().filter(function (m) { return m.t === 'me'; }).length;
        P.store('guideTransfer', { shop: shop, rounds: Math.min(20, n), total: n, ctx: c ? c.name : '', active: true });
        push({ t: 'sys', h: '已转接 ' + shop + ' 客服', link: link }); render(raw);
      }
      setTimeout(function () { BW.guide.close(); W.location.href = link; }, 700);
    });
  }

  BW.guide = {
    open: function (o) {
      o = o || {}; build();
      if (o.context) { openCtx = o.context; P.store('guideCtxOff', null); }
      render(ctxNow());
      gp.classList.add('is-open'); var dev = D.querySelector('.device'); if (dev) dev.classList.add('guide-docked');
      P.store('guideOpen', true);
      if (o.ask) send(o.ask);
      if (o.prefill) { var ta = $('textarea', gp); ta.value = o.prefill; ta.dispatchEvent(new Event('input')); ta.focus(); }
    },
    close: function () { if (gp) gp.classList.remove('is-open'); var dev = D.querySelector('.device'); if (dev) dev.classList.remove('guide-docked'); P.store('guideOpen', false); },
    reset: function () {   /* 退出登录：清空当前对话与上下文，回到新会话欢迎语（REQ-016 规则 9） */
      if (busy) { clearTimeout(waitT); clearInterval(streamT); busy = false; cur = null; if (gp) sendMode(false); }
      saveMsgs([]); openCtx = null; ['guideCtxOff', 'guideLastCtx', 'guideRemovedFor', 'guideTransfer'].forEach(function (k) { P.store(k, null); });
      if (gp) render(ctxNow());
    },
    /* —— 分包 B 新增的辅助接口（原型演示与 PG-041 / PG-042 使用；其他分包无需调用） —— */
    fault: function (mode) { faultMode = mode || ''; },   /* busy timeout budget ratelimit sitelimit offline kbfail datafail orderfail noorders locked pricechange noarchive transferfail noshop */
    backFromHuman: function () { var tr = P.store('guideTransfer'); if (tr) { tr.active = false; P.store('guideTransfer', tr); } push({ t: 'sys', h: '已返回 AI 导购' }); BW.guide.open(); },
    load: function (list) { saveMsgs(list || []); P.store('guideLastCtx', null); if (gp) render(ctxNow()); }
  };
  /* 原型标注条切换页面状态时（如 PG-004 切到「已下架」），面板按新的上下文刷新 */
  D.addEventListener('click', function (e) { if (e.target.closest && e.target.closest('[data-pa-state]') && gp && gp.classList.contains('is-open')) setTimeout(function () { render(ctxNow(), true); }, 0); });

  /* ---------------- 登录弹窗（PG-050） ---------------- */
  var lg, lgCb = null, lgCancel = null, lgOk = false, lgShown = false, DEMO_CODE = '482913', DEMO_PWD = 'inkstone2026';
  var lgDemo = null, lgFails = 0;   /* lgDemo：PG-050 演示场景 limit | smsfail | expired | locked | nopwd；lgFails：连续失败次数（P-11） */
  function buildLogin() {
    if (lg) return lg;
    lg = D.createElement('div'); lg.className = 'ov'; lg.id = 'login-ov';
    lg.innerHTML = '<div class="mask"></div><div class="modal lg-modal"><div class="modal-hd"><span>登录 / 注册</span><button class="x-btn" data-close>×</button></div><div class="modal-bd form-v">' +
      '<div class="tabs"><button class="on" data-lt="code">验证码登录</button><button data-lt="pwd">密码登录<span class="sprint">S2</span></button></div>' +
      '<div class="form-row"><div class="lbl req">手机号</div><div class="ctl"><input class="ipt" name="phone" maxlength="11" inputmode="numeric" placeholder="请输入 11 位手机号"><div class="form-err"></div></div></div>' +
      '<div class="form-row" data-lp="code"><div class="lbl req">验证码</div><div class="ctl"><div class="lg-code-row"><input class="ipt" name="code" maxlength="6" inputmode="numeric" placeholder="6 位数字"><button class="btn" data-lg="getcode" disabled>获取验证码</button></div><div class="lg-demo"></div><div class="form-err"></div></div></div>' +
      '<div class="form-row hidden" data-lp="pwd"><div class="lbl req">密码</div><div class="ctl"><input class="ipt" type="password" name="pwd" maxlength="20" placeholder="8–20 位，含字母和数字"><div class="form-err"></div><div class="form-tip"><a href="PG-053-security.html#view=reset">忘记密码？通过验证码重置</a></div></div></div>' +
      '<div class="form-row"><div class="ctl"><label class="check"><input type="checkbox" name="agree"><span>我已阅读并同意 <a href="PG-054-agreement.html#doc=user" target="_blank">《用户协议》</a> 和 <a href="PG-054-agreement.html#doc=privacy" target="_blank">《隐私政策》</a></span></label><div class="form-err"></div></div></div>' +
      '<div class="form-row"><div class="ctl"><label class="check web-only"><input type="checkbox" name="keep">7 天内免登录</label><label class="check client-only"><input type="checkbox" name="keepc">保持登录（30 天内免登录）</label></div></div>' +
      '<button class="btn btn-primary btn-lg btn-block" data-lg="submit">登录</button><div class="form-tip center mt8">未注册的手机号验证通过后将自动注册</div>' +
      '</div></div>';
    (D.querySelector('.device') || D.body).appendChild(lg);
    /* 关闭（×、遮罩、Esc）且未登录成功时回调 onCancel（直接打开需登录页面时回到上一页，ux-spec 6.9） */
    new MutationObserver(function () {
      var on = lg.classList.contains('is-open');
      if (on) { lgShown = true; return; }
      if (lgShown) { lgShown = false; if (!lgOk && lgCancel) { var f = lgCancel; lgCancel = null; f(); } }
    }).observe(lg, { attributes: true, attributeFilter: ['class'] });
    var phone = $('[name=phone]', lg), getc = $('[data-lg="getcode"]', lg), mode = 'code';
    phone.addEventListener('input', function () {
      phone.value = phone.value.replace(/\D/g, ''); var ok = /^1\d{10}$/.test(phone.value);
      getc.disabled = !ok || getc._cd; P.clearErrors(lg);
      if (phone.value.length === 11 && !ok) P.fieldError(phone, '请输入正确的手机号');
    });
    lg.addEventListener('click', function (e) {
      var t = e.target.closest('[data-lt],[data-lg]'); if (!t) return;
      if (t.hasAttribute('data-lt')) {
        mode = t.getAttribute('data-lt'); $$('[data-lt]', lg).forEach(function (b) { b.classList.toggle('on', b === t); });
        $$('[data-lp]', lg).forEach(function (r) { r.classList.toggle('hidden', r.getAttribute('data-lp') !== mode); }); return;
      }
      if (t.getAttribute('data-lg') === 'getcode') {
        var cf = $('[name=code]', lg); P.clearErrors(lg);
        if (lgDemo === 'limit') return P.fieldError(cf, '今日获取次数已达上限');                                   /* P-10 每天 10 次；不出现新的演示验证码 */
        if (lgDemo === 'smsfail') return P.fieldError(cf, '验证码发送失败，请稍后重试或使用密码登录');              /* 不计入当日次数；「或使用密码登录」S2 起 */
        $('.lg-demo', lg).innerHTML = '<span class="lg-demo-code">演示验证码：' + DEMO_CODE + '</span>';
        var n = 60; getc._cd = true; getc.disabled = true; getc.textContent = n + ' 秒后重新获取';
        var it = setInterval(function () { n--; getc.textContent = n + ' 秒后重新获取'; if (n <= 0) { clearInterval(it); getc._cd = false; getc.textContent = '获取验证码'; getc.disabled = !/^1\d{10}$/.test(phone.value); } }, 1000);
        return;
      }
      if (t.getAttribute('data-lg') === 'submit') {
        P.clearErrors(lg); var bad = false;
        if (!/^1\d{10}$/.test(phone.value)) { P.fieldError(phone, '请输入正确的手机号'); bad = true; }
        var c = $('[name=code]', lg), pw = $('[name=pwd]', lg);
        if (mode === 'code') { if (!c.value) { P.fieldError(c, '请输入验证码'); bad = true; } }
        else if (!pw.value) { P.fieldError(pw, '请输入密码'); bad = true; }
        var ag = $('[name=agree]', lg); if (!ag.checked) { P.fieldError(ag, '请先阅读并同意用户协议和隐私政策'); bad = true; }
        if (bad) return;
        P.submit(t, function () {
          var fld = mode === 'code' ? c : pw, LOCK = '失败次数过多，请 15 分钟后再试';   /* P-11：连续 5 次失败锁定 15 分钟，任何方式都不能登录 */
          if (lgDemo === 'locked' || lgFails >= 5) return P.fieldError(fld, LOCK);
          if (mode === 'code') {
            if (lgDemo === 'expired') { lgFails++; return P.fieldError(c, lgFails >= 5 ? LOCK : '验证码已过期，请重新获取'); }
            if (c.value !== DEMO_CODE) { lgFails++; return P.fieldError(c, lgFails >= 5 ? LOCK : '验证码错误'); }
          } else {
            if (lgDemo === 'nopwd') return P.fieldError(pw, '该账号未设置密码，请使用验证码登录');
            if (pw.value !== DEMO_PWD) { lgFails++; return P.fieldError(pw, lgFails >= 5 ? LOCK : '手机号或密码错误'); }
          }
          lgFails = 0; lgOk = true;
          P.setUser({ nick: '砚友' + phone.value.slice(7), phone: phone.value }); P.close(lg); P.toast('登录成功', 'ok');
          var cb = lgCb; lgCb = null; if (cb) cb();
        }, 700, '登录中…');
      }
    });
    return lg;
  }
  BW.login = {
    open: function (o) { o = o || {}; buildLogin(); lgCb = o.onSuccess || null; lgCancel = o.onCancel || null; lgOk = false; P.clearErrors(lg); P.open(lg); setTimeout(function () { $('[name=phone]', lg).focus(); }, 30); },
    /* 分包 B 新增（PG-050 演示用）：设置登录异常场景，null 为正常 */
    demo: function (k) { lgDemo = k || null; lgFails = k === 'locked' ? 5 : 0; }
  };
  /* 分包 B 新增：需登录页面的直接访问守卫（ux-spec 6.9）。游客：页面先显示加载骨架并弹出登录框，
     登录后加载本人数据（回到 normal 态并执行 onOk）；关闭登录框则回到上一页，没有上一页时回到首页。 */
  BW.guardPage = function (o) {
    o = o || {}; if (P.user()) return o.onOk && o.onOk();
    P.setState('loading');
    BW.login.open({ onSuccess: function () { P.setState(o.state || 'normal'); if (o.onOk) o.onOk(); },
      onCancel: function () { if (D.referrer && W.history.length > 1) W.history.back(); else W.location.href = 'PG-001-home.html'; } });
  };

  /* 跨页保持导购面板打开（模拟单页应用中面板常驻） */
  D.addEventListener('DOMContentLoaded', function () { if (P.store('guideOpen') && !(P.cfg && P.cfg.noGuide)) BW.guide.open(); });
  if (D.readyState !== 'loading' && P.store('guideOpen') && !(P.cfg && P.cfg.noGuide)) setTimeout(function () { BW.guide.open(); }, 0);
})(window, document);
