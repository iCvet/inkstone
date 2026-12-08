// 订单商品快照、订单摘要、收货信息、订单详情、买家订单操作（api/trade.md 第 4 节）
import type {
  CancelReason,
  CompleteMethod,
  OrderStatus,
  ProductType,
  SevenDayReturn,
} from '../enums/codes'
import type { AftersaleEntry, AftersaleSummary } from './aftersale'
import type { DateTime, Money, ShopBrief } from './common'
import type { ShipmentInfo } from './fulfillment'
import type { PaymentBrief, ReturnBackBrief } from './payment'
import type { SettlementBrief } from './settlement'
import type { OperationRecord } from './system'

/** 订单商品快照（trade.md 4.1）。 */
export interface OrderItemSnapshot {
  order_item_id: number
  product_id: number
  sku_id: number
  product_type: ProductType
  product_name: string
  main_image_url: string
  /** 孤品为 null */
  spec_text: string | null
  unit_price: Money
  quantity: number
  item_amount: Money
  seven_day_return: SevenDayReturn
  /** 孤品确认记录；标准品为 null */
  unique_confirmation: { text: string; confirmed_at: DateTime } | null
  refunded_amount: Money
  refunded_qty: number
  /** 售后入口（trade.md 4.5、aftersale.md 4.3；S2 起返回） */
  aftersale_entry?: AftersaleEntry
}

/** 订单摘要中的商品（`OrderItemSnapshot` 子集）。 */
export type OrderItemBrief = Pick<
  OrderItemSnapshot,
  | 'order_item_id'
  | 'product_id'
  | 'product_type'
  | 'product_name'
  | 'main_image_url'
  | 'spec_text'
  | 'quantity'
  | 'unit_price'
>

/** 订单摘要（trade.md 4.2）。 */
export interface OrderSummary {
  order_no: string
  status: OrderStatus
  created_at: DateTime
  shop: ShopBrief
  items: OrderItemBrief[]
  item_count: number
  payable_amount: Money
  refunded_amount: Money
  pay_deadline: DateTime
  paid_at: DateTime | null
  shipped_at: DateTime | null
  completed_at: DateTime | null
  cancelled_at: DateTime | null
  closed_at: DateTime | null
  complete_method: CompleteMethod | null
  cancel_reason: CancelReason | null
  auto_confirm_at: DateTime | null
  is_auto_confirm_paused: boolean
  aftersale_deadline: DateTime | null
  has_active_aftersale: boolean
  active_aftersale_no: string | null
}

/** 收货信息（trade.md 4.3）：脱敏视图中 `receiver_phone`、`detail` 为 null。 */
export interface ReceiverInfo {
  receiver_name: string
  receiver_phone: string | null
  receiver_phone_masked: string
  province_name: string
  city_name: string
  district_name: string
  detail: string | null
  is_masked: boolean
}

/** 买家标识（商家、运营视图）。 */
export interface BuyerBrief {
  nickname: string
  phone_masked: string
}

/** 订单金额（trade.md 4.4 `amounts`）。 */
export interface OrderAmounts {
  goods_amount: Money
  freight_amount: Money
  payable_amount: Money
  /** 未付为 null */
  paid_amount: Money | null
  refunded_amount: Money
}

/** 订单详情（trade.md 4.4）= `OrderSummary` 全部字段 + 下列字段；标注视图的字段按 1.2.2 取舍。 */
export interface OrderDetail extends Omit<OrderSummary, 'items'> {
  items: OrderItemSnapshot[]
  receiver: ReceiverInfo
  /** 商家、运营视图 */
  buyer?: BuyerBrief
  buyer_remark: string | null
  amounts: OrderAmounts
  payment: PaymentBrief | null
  return_backs: ReturnBackBrief[]
  shipment: ShipmentInfo | null
  aftersales: AftersaleSummary[]
  /** 商家、运营视图 */
  settlement?: SettlementBrief | null
  /** 商家、运营视图 */
  operation_records?: OperationRecord[]
}

/** 买家订单操作（trade.md 4.5）：按钮可用性以服务端为准，前端不推算规则。 */
export interface BuyerOrderActions {
  can_pay: boolean
  can_cancel: boolean
  is_pay_confirming: boolean
  can_confirm_receipt: boolean
  confirm_receipt_disabled_reason: 'HAS_ACTIVE_AFTERSALE' | null
  can_merge_pay: boolean
}
