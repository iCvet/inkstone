// 枚举编码（database.md 第 5 节）：接口、页面、测试一律使用这些编码；中文名见 local-dicts.ts（API-395 的本地兜底）。
// API-395 字典类型对应的 24 个枚举由 local-dicts.ts 的本地字典推导（DictCode），编码只写一次；
// 其余不在公共字典中的枚举在此直接列出。页面任务需要新的枚举时在此补充，编码必须与第 5 节一致。
import type { DictCode } from './local-dicts'

// 5.1 通用
export type OperatorType = 'BUYER' | 'MERCHANT' | 'OPS' | 'SYSTEM'
export type ExpressCompany = DictCode<'EXPRESS_COMPANY'>

// 5.2 店铺与入驻
export type ShopStatus = DictCode<'SHOP_STATUS'>
export type ApplicationStatus = DictCode<'APPLICATION_STATUS'>
export type EntityType = DictCode<'ENTITY_TYPE'>

// 5.3 商品
export type ProductType = DictCode<'PRODUCT_TYPE'>
export type ProductCategory = DictCode<'PRODUCT_CATEGORY'>
export type ProductStatus = DictCode<'PRODUCT_STATUS'>
export type StoneType = DictCode<'STONE_TYPE'>
export type DrainageType = DictCode<'DRAINAGE_TYPE'>
/** 买家端展示状态（database.md 5.18 派生，catalog.md 3.1）。 */
export type ProductDisplayStatus =
  'NOT_FOUND' | 'OFF_SHELF' | 'SOLD' | 'LOCKED' | 'SOLD_OUT' | 'ON_SALE'

// 5.4 文化档案
export type ArchiveVersionStatus = DictCode<'ARCHIVE_VERSION_STATUS'>
export type ArchiveCheckpoint = DictCode<'ARCHIVE_CHECKPOINT'>

// 5.5 通用知识条目
export type KnowledgeEntryStatus = DictCode<'KNOWLEDGE_ENTRY_STATUS'>
export type KnowledgeCategory = DictCode<'KNOWLEDGE_CATEGORY'>
export type KnowledgeSourceType = DictCode<'KNOWLEDGE_SOURCE_TYPE'>

// 5.6 知识库与导购
export type ChunkSourceType = 'ARCHIVE' | 'ENTRY'
export type FeedbackReason = DictCode<'FEEDBACK_REASON'>

// 5.9 订单
export type OrderStatus = DictCode<'ORDER_STATUS'>
export type CompleteMethod = 'BUYER_CONFIRMED' | 'AUTO_CONFIRMED'
export type CancelReason = DictCode<'CANCEL_REASON'>
/** 订单快照中的七天无理由属性（trade.md 4.1）。 */
export type SevenDayReturn = 'SUPPORTED' | 'NOT_SUPPORTED'

// 5.8 / trade.md 4.6 购物车项状态
export type CartItemState = 'AVAILABLE' | 'LOCKED' | 'INVALID'
export type CartInvalidReason = 'SOLD' | 'OFF_SHELF' | 'SOLD_OUT'

// 5.10 支付、异常款项退回与退款
export type PayChannel = DictCode<'PAY_CHANNEL'>
export type ReturnBackReason = DictCode<'RETURN_BACK_REASON'>
export type ReturnBackStatus = 'RETURNING' | 'RETURNED' | 'FAILED'
export type RefundStatus = 'PROCESSING' | 'SUCCEEDED' | 'FAILED'
export type RefundInitiatorType = 'SYSTEM' | 'OPS'

// 5.11 履约
export type TraceNode = 'COLLECTED' | 'IN_TRANSIT' | 'ARRIVED_CITY' | 'DELIVERING' | 'SIGNED'

// 5.12 售后
export type AftersaleType = DictCode<'AFTERSALE_TYPE'>
export type AftersaleStatus = DictCode<'AFTERSALE_STATUS'>
export type AftersaleReason = DictCode<'AFTERSALE_REASON'>

// 5.13 结算
export type SettlementStatus = DictCode<'SETTLEMENT_STATUS'>

// 5.14 站内消息
export type NoticeEventType = DictCode<'NOTICE_EVENT_TYPE'>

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
