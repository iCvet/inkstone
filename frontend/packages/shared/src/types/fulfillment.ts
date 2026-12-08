// 发货信息、物流轨迹、商家订单列表项（api/fulfillment.md 第 4 节）
import type { AftersaleStatus, AftersaleType, ExpressCompany, TraceNode } from '../enums/codes'
import type { DateTime } from './common'
import type { BuyerBrief, OrderSummary } from './trade'

/** 运单：快递公司 + 运单号（`OTHER` 时 `express_company_name` 为商家填写的名称）。 */
export interface ShipmentWaybill {
  express_company: ExpressCompany
  express_company_name: string | null
  tracking_no: string
}

/** 物流修改记录（时间倒序）。 */
export interface ShipmentModification {
  modified_at: DateTime
  before: ShipmentWaybill
  after: ShipmentWaybill
}

/** 发货信息（fulfillment.md 4.1，订单详情 `shipment`）。 */
export interface ShipmentInfo extends ShipmentWaybill {
  shipped_at: DateTime
  updated_at: DateTime | null
  /** 商家、运营视图 */
  modifications?: ShipmentModification[]
}

/** 物流轨迹节点。 */
export interface LogisticsTraceItem {
  node: TraceNode
  description: string
  occurred_at: DateTime
}

/** 物流轨迹（fulfillment.md 4.2）：`traces` 按时间倒序。 */
export interface LogisticsTrace extends ShipmentWaybill {
  shipped_at: DateTime
  trace_state: 'HAS_NODES' | 'NO_NODES'
  traces: LogisticsTraceItem[]
  latest_node: TraceNode | null
  latest_node_at: DateTime | null
}

/** 商家订单列表项（fulfillment.md 4.3）= `OrderSummary` + 下列字段。 */
export interface MerchantOrderListItem extends OrderSummary {
  buyer: BuyerBrief
  /** 「省 市 区县」 */
  receiver_region: string
  active_aftersale: {
    aftersale_no: string
    aftersale_type: AftersaleType
    status: AftersaleStatus
  } | null
  shipment_brief: ShipmentWaybill | null
  can_ship: boolean
  ship_disabled_reason: 'HAS_PENDING_REFUND' | null
}
