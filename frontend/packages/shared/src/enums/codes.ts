// 枚举编码（database.md 第 5 节）：接口、页面、测试一律使用这些编码；中文名见 local-dicts.ts（API-395 的本地兜底）。
// 只登记前端共享结构与错误码 data 中用到的枚举；页面任务需要新的枚举时在此补充，编码必须与第 5 节一致。

// 5.1 通用
export type OperatorType = 'BUYER' | 'MERCHANT' | 'OPS' | 'SYSTEM'
export type ExpressCompany = 'SF' | 'JD' | 'EMS' | 'ZTO' | 'YTO' | 'YUNDA' | 'STO' | 'JT' | 'OTHER'

// 5.2 店铺与入驻
export type ShopStatus = 'OPEN' | 'FROZEN'
export type ApplicationStatus = 'DRAFT' | 'PENDING_REVIEW' | 'APPROVED' | 'REJECTED'
export type EntityType = 'INDIVIDUAL' | 'INDIVIDUAL_BUSINESS' | 'ENTERPRISE'

// 5.3 商品
export type ProductType = 'UNIQUE' | 'STANDARD'
export type ProductCategory = 'INKSTONE' | 'TEA_TRAY' | 'ORNAMENT'
export type ProductStatus =
  'DRAFT' | 'ON_SALE' | 'LOCKED' | 'SOLD' | 'OFF_SHELF' | 'VIOLATION_OFF' | 'DELETED'
export type StoneType = 'DUAN' | 'SHE' | 'TAO' | 'CHENGNI' | 'WUJIN' | 'OTHER'
export type DrainageType = 'STORAGE' | 'DRAIN' | 'NONE'
/** 买家端展示状态（database.md 5.18 派生，catalog.md 3.1）。 */
export type ProductDisplayStatus =
  'NOT_FOUND' | 'OFF_SHELF' | 'SOLD' | 'LOCKED' | 'SOLD_OUT' | 'ON_SALE'

// 5.4 文化档案
export type ArchiveVersionStatus =
  'DRAFT' | 'PENDING_REVIEW' | 'APPROVED' | 'REJECTED' | 'EXPIRED' | 'OFFLINE' | 'VOIDED'
export type ArchiveCheckpoint =
  | 'A_CONSISTENT'
  | 'B_EVIDENCE'
  | 'C_NO_EXAGGERATION'
  | 'D_NO_ANTIQUE'
  | 'E_NO_INSTRUCTION_OR_ADS'
  | 'F_LEGAL'

// 5.5 通用知识条目
export type KnowledgeEntryStatus = 'DRAFT' | 'PUBLISHED' | 'OFFLINE'
export type KnowledgeCategory =
  | 'ORIGIN'
  | 'PIT'
  | 'STONE_PATTERN'
  | 'SHAPE'
  | 'CARVING_THEME'
  | 'CRAFT'
  | 'TEA_TRAY_ORNAMENT'
  | 'CARE'
  | 'HISTORY'
export type KnowledgeSourceType = 'BOOK' | 'PAPER' | 'WEBSITE' | 'MUSEUM' | 'OTHER'

// 5.6 知识库与导购
export type ChunkSourceType = 'ARCHIVE' | 'ENTRY'
export type FeedbackReason = 'INACCURATE' | 'NOT_ANSWERED' | 'UNTRUSTED_SOURCE' | 'OTHER'

// 5.9 订单
export type OrderStatus =
  'PENDING_PAYMENT' | 'PENDING_SHIPMENT' | 'SHIPPED' | 'COMPLETED' | 'CANCELLED' | 'CLOSED'
export type CompleteMethod = 'BUYER_CONFIRMED' | 'AUTO_CONFIRMED'
export type CancelReason =
  | 'BUYER_NOT_WANTED'
  | 'BUYER_WRONG_INFO'
  | 'BUYER_OTHER'
  | 'SYSTEM_PAY_TIMEOUT'
  | 'SYSTEM_PRODUCT_VIOLATION'
  | 'SYSTEM_SHOP_FROZEN'
/** 订单快照中的七天无理由属性（trade.md 4.1）。 */
export type SevenDayReturn = 'SUPPORTED' | 'NOT_SUPPORTED'

// 5.8 / trade.md 4.6 购物车项状态
export type CartItemState = 'AVAILABLE' | 'LOCKED' | 'INVALID'
export type CartInvalidReason = 'SOLD' | 'OFF_SHELF' | 'SOLD_OUT'

// 5.10 支付、异常款项退回与退款
export type PayChannel = 'MOCK' | 'ALIPAY_SANDBOX'
export type ReturnBackReason =
  'ORDER_CANCELLED' | 'PAYMENT_INVALID' | 'DUPLICATE_PAYMENT' | 'AMOUNT_MISMATCH'
export type ReturnBackStatus = 'RETURNING' | 'RETURNED' | 'FAILED'
export type RefundStatus = 'PROCESSING' | 'SUCCEEDED' | 'FAILED'
export type RefundInitiatorType = 'SYSTEM' | 'OPS'

// 5.11 履约
export type TraceNode = 'COLLECTED' | 'IN_TRANSIT' | 'ARRIVED_CITY' | 'DELIVERING' | 'SIGNED'

// 5.12 售后
export type AftersaleType = 'REFUND_ONLY' | 'RETURN_REFUND'
export type AftersaleStatus =
  | 'PENDING_MERCHANT'
  | 'PENDING_RETURN'
  | 'PENDING_RECEIPT'
  | 'REFUNDING'
  | 'REFUND_FAILED'
  | 'REFUNDED'
  | 'CANCELLED'
  | 'CLOSED'
  | 'REJECTED'
export type AftersaleReason =
  'SEVEN_DAYS' | 'NOT_AS_DESCRIBED' | 'DAMAGED' | 'MISSING_OR_WRONG' | 'NOT_RECEIVED' | 'OTHER'

// 5.13 结算
export type SettlementStatus = 'PENDING' | 'SETTLEABLE' | 'SETTLED' | 'CANCELLED'

// 5.14 站内消息
export type NoticeEventType =
  | 'ORDER_PAID'
  | 'ORDER_TIMEOUT_CANCELLED'
  | 'ORDER_SHIPPED'
  | 'ORDER_AUTO_CONFIRMED'
  | 'AFTERSALE_AGREED'
  | 'AFTERSALE_REJECTED'
  | 'AFTERSALE_REFUNDED'
  | 'AFTERSALE_REFUND_FAILED'
  | 'AFTERSALE_CLOSED'
  | 'RETURN_BACK_DONE'
  | 'CS_REPLIED'
  | 'NEW_PAID_ORDER'
  | 'ORDER_CONFIRMED'
  | 'NEW_AFTERSALE'
  | 'AFTERSALE_DEADLINE_REMIND'
  | 'RETURN_SHIPPED'
  | 'NEW_LEAVE_MESSAGE'
  | 'ARCHIVE_REVIEWED'
  | 'APPLICATION_REVIEWED'
  | 'PRODUCT_VIOLATION'
  | 'SHOP_FROZEN'
  | 'PRODUCT_VIOLATION_LIFTED'
  | 'SHOP_UNFROZEN'
  | 'SETTLEMENT_SETTLED'

// 5.15 文件
export type FilePurpose =
  | 'PRODUCT_IMAGE'
  | 'PRODUCT_VIDEO'
  | 'DESCRIPTION_IMAGE'
  | 'ARCHIVE_IMAGE'
  | 'REFERENCE_IMAGE'
  | 'KNOWLEDGE_IMAGE'
  | 'SHOP_LOGO'
  | 'QUALIFICATION'
  | 'WORKS_IMAGE'
  | 'AFTERSALE_EVIDENCE'
  | 'REJECT_EVIDENCE'
  | 'CS_IMAGE'
export type FileVisibility = 'PUBLIC' | 'PRIVATE'
