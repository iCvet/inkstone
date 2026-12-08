// 售后摘要与售后入口（api/aftersale.md 4.1、4.3；结构先行定义，S2 填充）
import type { AftersaleReason, AftersaleStatus, AftersaleType, ProductType } from '../enums/codes'
import type { DateTime, Money, ShopBrief } from './common'

/** 售后摘要（aftersale.md 4.1）。 */
export interface AftersaleSummary {
  aftersale_no: string
  order_no: string
  order_item_id: number
  shop: ShopBrief
  product: {
    product_id: number
    product_type: ProductType
    product_name: string
    main_image_url: string
    spec_text: string | null
  }
  aftersale_type: AftersaleType
  reason: AftersaleReason
  is_before_shipment: boolean
  refund_qty: number | null
  refund_amount: Money
  status: AftersaleStatus
  current_deadline_type: 'HANDLE' | 'RETURN' | 'RECEIVE' | null
  current_deadline: DateTime | null
  applied_at: DateTime
  finished_at: DateTime | null
  /** 该订单商品第 n 次申请（派生） */
  apply_seq: number
}

/** 售后入口（aftersale.md 4.3）。 */
export interface AftersaleEntry {
  state: 'APPLY' | 'IN_PROGRESS' | 'EXPIRED' | 'LIMIT_REACHED' | 'FULLY_REFUNDED' | 'NONE'
  active_aftersale_no: string | null
  apply_count: number
  apply_limit: number
}
