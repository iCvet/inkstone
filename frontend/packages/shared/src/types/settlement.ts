// 结算记录摘要、列表项与汇总（api/settlement.md 第 4 节）
import type { SettlementStatus, ShopStatus } from '../enums/codes'
import type { DateTime, Money, Rate, ShopBrief } from './common'

/** 结算记录摘要（settlement.md 4.1，订单详情 `settlement`，商家 / 运营视图）。 */
export interface SettlementBrief {
  record_no: string
  status: SettlementStatus
  merchant_amount: Money
}

export type SettlementStatusNote =
  | 'FREEZING'
  | 'FREEZING_WITH_AFTERSALE'
  | 'HELD_BY_AFTERSALE'
  | 'SETTLEABLE'
  | 'SHOP_FROZEN'
  | 'SETTLED'
  | 'ALL_REFUNDED'

/** 结算记录列表项（settlement.md 4.2）。 */
export interface SettlementRecordItem {
  record_no: string
  generated_at: DateTime
  order_no: string
  shop: ShopBrief & { shop_status: ShopStatus }
  product_summary: string
  paid_amount: Money
  refunded_amount: Money
  settle_base_amount: Money
  commission_rate: Rate
  commission_amount: Money
  merchant_amount: Money
  status: SettlementStatus
  status_note: SettlementStatusNote
  settleable_at: DateTime
  settled_at: DateTime | null
  batch_no: string | null
  can_select: boolean
  select_disabled_reason: 'NOT_SETTLEABLE' | 'SHOP_FROZEN' | null
}

export interface SettlementStatusTotal {
  count: number
  merchant_total: Money
}

/** 汇总（settlement.md 4.3）。 */
export interface SettlementSummary {
  ledger: {
    count: number
    paid_total: Money
    refunded_total: Money
    settle_base_total: Money
    commission_total: Money
    merchant_total: Money
  }
  by_status: Record<SettlementStatus, SettlementStatusTotal>
  settled_commission_total: Money
}
