// 公共字典（API-395）的本地兜底：编码、中文名与展示顺序取自 database.md 第 5 节，附加文字（extra）与后端字典枚举一致。
// 页面一律经 dictionary.ts 取中文名：加载到 API-395 后以服务端为准，加载失败或尚未加载时用本表。
// 与设计文档的一致性由 local-dicts.spec.ts 运行时解析 database.md 第 5 节校验（CR-T-004 建议 5(b)）。

/** API-395 支持的字典类型（api/system.md API-395）。 */
export const DICT_TYPES = [
  'PRODUCT_CATEGORY',
  'PRODUCT_TYPE',
  'PRODUCT_STATUS',
  'STONE_TYPE',
  'DRAINAGE_TYPE',
  'ARCHIVE_VERSION_STATUS',
  'ARCHIVE_CHECKPOINT',
  'KNOWLEDGE_CATEGORY',
  'KNOWLEDGE_ENTRY_STATUS',
  'KNOWLEDGE_SOURCE_TYPE',
  'SHOP_STATUS',
  'APPLICATION_STATUS',
  'ENTITY_TYPE',
  'EXPRESS_COMPANY',
  'ORDER_STATUS',
  'CANCEL_REASON',
  'AFTERSALE_TYPE',
  'AFTERSALE_STATUS',
  'AFTERSALE_REASON',
  'SETTLEMENT_STATUS',
  'PAY_CHANNEL',
  'RETURN_BACK_REASON',
  'NOTICE_EVENT_TYPE',
  'FEEDBACK_REASON',
] as const

export type DictType = (typeof DICT_TYPES)[number]

/** 字典条目（API-395 响应 `dicts.<类型>[]`）。 */
export interface DictEntry {
  code: string
  label: string
  /** 展示顺序，从 1 开始 */
  sort: number
  /** 附加展示文字：取消原因 `buyer_label` / `merchant_label`、审核要点 `full_text`、石种 `allowed_categories` */
  extra: Record<string, unknown>
}

export type Dicts = Record<DictType, readonly DictEntry[]>

type Item<C extends string = string> = readonly [
  code: C,
  label: string,
  extra?: Record<string, unknown>,
]

/** 编码保留字面量类型的字典条目，供 codes.ts 推导联合类型（CR-T-005 问题 2：编码单一来源）。 */
export interface CodedDictEntry<C extends string> extends DictEntry {
  code: C
}

function entries<const C extends string>(...items: Item<C>[]): readonly CodedDictEntry<C>[] {
  return items.map(([code, label, extra = {}], i) => ({ code, label, sort: i + 1, extra }))
}

const cancel = <const C extends string>(
  code: C,
  buyerLabel: string,
  merchantLabel: string,
): Item<C> => [code, merchantLabel, { buyer_label: buyerLabel, merchant_label: merchantLabel }]

const checkpoint = <const C extends string>(code: C, label: string, fullText: string): Item<C> => [
  code,
  label,
  { full_text: fullText },
]

const PRODUCT_CATEGORY = entries(
  ['INKSTONE', '砚台'],
  ['TEA_TRAY', '石茶盘（茶海）'],
  ['ORNAMENT', '案头摆件'],
)

const stone = <const C extends string>(
  code: C,
  label: string,
  ...categories: (typeof PRODUCT_CATEGORY)[number]['code'][]
): Item<C> => [code, label, { allowed_categories: categories }]

const DICTS = {
  PRODUCT_CATEGORY,
  PRODUCT_TYPE: entries(['UNIQUE', '孤品'], ['STANDARD', '标准品']),
  PRODUCT_STATUS: entries(
    ['DRAFT', '草稿'],
    ['ON_SALE', '在售'],
    ['LOCKED', '已锁定'],
    ['SOLD', '已售出'],
    ['OFF_SHELF', '已下架'],
    ['VIOLATION_OFF', '违规下架'],
    ['DELETED', '已删除'],
  ),
  STONE_TYPE: entries(
    stone('DUAN', '端石', 'INKSTONE', 'TEA_TRAY'),
    stone('SHE', '歙石', 'INKSTONE', 'TEA_TRAY'),
    stone('TAO', '洮河石', 'INKSTONE'),
    stone('CHENGNI', '澄泥', 'INKSTONE'),
    stone('WUJIN', '乌金石', 'TEA_TRAY'),
    stone('OTHER', '其他', 'INKSTONE', 'TEA_TRAY'),
  ),
  DRAINAGE_TYPE: entries(['STORAGE', '储水式'], ['DRAIN', '排水式'], ['NONE', '无']),
  ARCHIVE_VERSION_STATUS: entries(
    ['DRAFT', '草稿'],
    ['PENDING_REVIEW', '待审核'],
    ['APPROVED', '已通过'],
    ['REJECTED', '已驳回'],
    ['EXPIRED', '已失效'],
    ['OFFLINE', '已下线'],
    ['VOIDED', '已作废'],
  ),
  // 全文取自 PRD REQ-012 规则 3 a–f（与后端 ArchiveCheckpoint 相同）
  ARCHIVE_CHECKPOINT: entries(
    checkpoint(
      'A_CONSISTENT',
      '内容与实物图、类目属性一致',
      '内容与商品实物图、类目属性一致（如石种、题材）',
    ),
    checkpoint(
      'B_EVIDENCE',
      '典故人物获奖附可核验依据',
      '历史典故、历史人物关联、获奖等陈述附有可以核验的依据',
    ),
    checkpoint(
      'C_NO_EXAGGERATION',
      '无夸大或投资性宣传',
      '没有夸大或投资性宣传（如「必定升值」「保值首选」）',
    ),
    checkpoint('D_NO_ANTIQUE', '无暗示文物古董', '现代工艺品没有暗示文物或古董属性的表述'),
    checkpoint(
      'E_NO_INSTRUCTION_OR_ADS',
      '无指令性文字推广联系方式外链',
      '没有指令性文字、与商品无关的推广、联系方式或外部链接',
    ),
    checkpoint('F_LEGAL', '无违法违规', '没有违法违规内容'),
  ),
  KNOWLEDGE_CATEGORY: entries(
    ['ORIGIN', '名砚与产地'],
    ['PIT', '坑口'],
    ['STONE_PATTERN', '石品花纹'],
    ['SHAPE', '形制'],
    ['CARVING_THEME', '雕刻题材与寓意'],
    ['CRAFT', '制作工艺'],
    ['TEA_TRAY_ORNAMENT', '石茶盘与摆件'],
    ['CARE', '使用与保养'],
    ['HISTORY', '历史与典故'],
  ),
  KNOWLEDGE_ENTRY_STATUS: entries(
    ['DRAFT', '草稿'],
    ['PUBLISHED', '已发布'],
    ['OFFLINE', '已下线'],
  ),
  KNOWLEDGE_SOURCE_TYPE: entries(
    ['BOOK', '书籍'],
    ['PAPER', '论文'],
    ['WEBSITE', '官方或机构网站'],
    ['MUSEUM', '博物馆资料'],
    ['OTHER', '其他'],
  ),
  SHOP_STATUS: entries(['OPEN', '营业中'], ['FROZEN', '已冻结']),
  APPLICATION_STATUS: entries(
    ['DRAFT', '草稿'],
    ['PENDING_REVIEW', '待审核'],
    ['APPROVED', '已通过'],
    ['REJECTED', '已驳回'],
  ),
  ENTITY_TYPE: entries(
    ['INDIVIDUAL', '个人'],
    ['INDIVIDUAL_BUSINESS', '个体工商户'],
    ['ENTERPRISE', '企业'],
  ),
  EXPRESS_COMPANY: entries(
    ['SF', '顺丰速运'],
    ['JD', '京东物流'],
    ['EMS', '中国邮政 EMS'],
    ['ZTO', '中通'],
    ['YTO', '圆通'],
    ['YUNDA', '韵达'],
    ['STO', '申通'],
    ['JT', '极兔'],
    ['OTHER', '其他'],
  ),
  ORDER_STATUS: entries(
    ['PENDING_PAYMENT', '待支付'],
    ['PENDING_SHIPMENT', '待发货'],
    ['SHIPPED', '已发货'],
    ['COMPLETED', '已完成'],
    ['CANCELLED', '已取消'],
    ['CLOSED', '已关闭'],
  ),
  // 中文名取商家端 / 运营端写法（能区分全部 6 项）；买家端写法在 extra.buyer_label（ux-spec 5.7.1）
  CANCEL_REASON: entries(
    cancel('BUYER_NOT_WANTED', '不想买了', '买家取消 · 不想买了'),
    cancel('BUYER_WRONG_INFO', '信息填错了', '买家取消 · 信息填错了'),
    cancel('BUYER_OTHER', '其他', '买家取消 · 其他'),
    cancel('SYSTEM_PAY_TIMEOUT', '超时未支付', '系统取消 · 超时未支付'),
    cancel('SYSTEM_PRODUCT_VIOLATION', '商品已下架', '系统取消 · 商品违规下架'),
    cancel('SYSTEM_SHOP_FROZEN', '商品已下架', '系统取消 · 店铺冻结'),
  ),
  AFTERSALE_TYPE: entries(['REFUND_ONLY', '仅退款'], ['RETURN_REFUND', '退货退款']),
  AFTERSALE_STATUS: entries(
    ['PENDING_MERCHANT', '待商家处理'],
    ['PENDING_RETURN', '待买家退货'],
    ['PENDING_RECEIPT', '待商家收货'],
    ['REFUNDING', '退款中'],
    ['REFUND_FAILED', '退款异常'],
    ['REFUNDED', '已退款'],
    ['CANCELLED', '已撤销'],
    ['CLOSED', '已关闭'],
    ['REJECTED', '已拒绝'],
  ),
  AFTERSALE_REASON: entries(
    ['SEVEN_DAYS', '七天无理由'],
    ['NOT_AS_DESCRIBED', '商品与描述不符'],
    ['DAMAGED', '商品破损或瑕疵'],
    ['MISSING_OR_WRONG', '少件或错发'],
    ['NOT_RECEIVED', '未收到货'],
    ['OTHER', '其他'],
  ),
  SETTLEMENT_STATUS: entries(
    ['PENDING', '待结算'],
    ['SETTLEABLE', '可结算'],
    ['SETTLED', '已结算'],
    ['CANCELLED', '已取消'],
  ),
  PAY_CHANNEL: entries(['MOCK', '模拟支付'], ['ALIPAY_SANDBOX', '支付宝（沙箱）']),
  RETURN_BACK_REASON: entries(
    ['ORDER_CANCELLED', '订单已取消后到账'],
    ['PAYMENT_INVALID', '支付单已失效后到账'],
    ['DUPLICATE_PAYMENT', '重复付款'],
    ['AMOUNT_MISMATCH', '金额不一致'],
  ),
  NOTICE_EVENT_TYPE: entries(
    ['ORDER_PAID', '支付成功'],
    ['ORDER_TIMEOUT_CANCELLED', '订单超时取消'],
    ['ORDER_SHIPPED', '商家已发货'],
    ['ORDER_AUTO_CONFIRMED', '系统自动确认收货'],
    ['AFTERSALE_AGREED', '售后已同意'],
    ['AFTERSALE_REJECTED', '售后被拒绝'],
    ['AFTERSALE_REFUNDED', '退款成功'],
    ['AFTERSALE_REFUND_FAILED', '退款异常'],
    ['AFTERSALE_CLOSED', '售后已关闭'],
    ['RETURN_BACK_DONE', '异常支付已原路退回'],
    ['CS_REPLIED', '商家回复了客服消息或留言'],
    ['NEW_PAID_ORDER', '新的已支付订单'],
    ['ORDER_CONFIRMED', '买家确认收货'],
    ['NEW_AFTERSALE', '新的售后申请'],
    ['AFTERSALE_DEADLINE_REMIND', '售后处理截止前 12 小时提醒'],
    ['RETURN_SHIPPED', '买家已寄回退货'],
    ['NEW_LEAVE_MESSAGE', '新留言'],
    ['ARCHIVE_REVIEWED', '文化档案审核结果'],
    ['APPLICATION_REVIEWED', '入驻审核结果'],
    ['PRODUCT_VIOLATION', '商品被违规下架'],
    ['SHOP_FROZEN', '店铺已被冻结'],
    ['PRODUCT_VIOLATION_LIFTED', '商品已解除违规'],
    ['SHOP_UNFROZEN', '店铺已解除冻结'],
    ['SETTLEMENT_SETTLED', '结算记录已结算'],
  ),
  FEEDBACK_REASON: entries(
    ['INACCURATE', '内容不准确'],
    ['NOT_ANSWERED', '没有回答我的问题'],
    ['UNTRUSTED_SOURCE', '来源不可信'],
    ['OTHER', '其他'],
  ),
} as const satisfies Dicts

/**
 * 字典类型的编码联合类型，由本地字典推导：codes.ts 中 24 个字典枚举都由此得出，
 * 编码只在本文件写一次，与 database.md 第 5 节的一致性由 local-dicts.spec.ts 校验。
 */
export type DictCode<T extends DictType> = (typeof DICTS)[T][number]['code']

// 编译期自检：任何字典的编码都不得被拓宽成 string（否则联合类型失去约束）。
type WidenedDicts = { [T in DictType]: string extends DictCode<T> ? T : never }[DictType]
const noWidenedDicts: [WidenedDicts] extends [never] ? true : WidenedDicts = true
void noWidenedDicts

/** 本地兜底字典，冻结后共享，调用方不得修改。 */
export const LOCAL_DICTS: Readonly<Dicts> = Object.freeze(DICTS)
